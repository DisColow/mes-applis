class_name Partage
extends Node
## La carte passe du PC au téléphone par le Wi-Fi de la maison, sans rien brancher ni passer par internet.
## Le PC attend. Le téléphone crie « il y a quelqu'un ? » à tout le réseau ; le PC répond, et le téléphone vient chercher la carte.

signal donnee(a: String)
signal recue(c: Carte)
signal rate(pourquoi: String)

const PORT := 47813
const APPEL := "IBREAKYOU? 1"
const REPONSE := "IBREAKYOU! 1"
const MARQUE := 0x31594249  ## « IBY1 »
const PATIENCE := 14.0

var ou_crier: PackedStringArray = []  ## Vide : tout le réseau. Les essais crient sur place.
var _udp := PacketPeerUDP.new()
var _tcp := TCPServer.new()
var _paquet := PackedByteArray()
var _clients: Array[Dictionary] = []
var _donne := false
var _cherche := false
var _t := 0.0
var _cri := 0.0
var _prise: StreamPeerTCP
var _lu := PackedByteArray()


func _init() -> void:
	process_mode = PROCESS_MODE_ALWAYS


static func emballe(c: Carte) -> PackedByteArray:
	var brut := c.en_texte().to_utf8_buffer()
	var serre := brut.compress(FileAccess.COMPRESSION_ZSTD)
	var p := PackedByteArray()
	p.resize(12)
	p.encode_u32(0, MARQUE)
	p.encode_u32(4, serre.size())
	p.encode_u32(8, brut.size())
	p.append_array(serre)
	return p


## La carte d'un paquet entier, ou null.
static func deballe(p: PackedByteArray) -> Carte:
	if p.size() < 12 or p.decode_u32(0) != MARQUE or p.size() != 12 + p.decode_u32(4) or p.decode_u32(8) > Carte.MAX_OCTETS:
		return null
	return Carte.lis(p.slice(12).decompress(p.decode_u32(8), FileAccess.COMPRESSION_ZSTD).get_string_from_utf8())


# --- Le PC -------------------------------------------------------------------------

func donne(c: Carte) -> bool:
	_paquet = emballe(c)
	if _donne:
		return true
	_donne = _udp.bind(PORT) == OK and _tcp.listen(PORT) == OK
	if not _donne:
		arrete()
	return _donne


func _process_donne() -> void:
	while _udp.get_available_packet_count() > 0:
		var p := _udp.get_packet()
		if p.size() < 64 and p.get_string_from_ascii() == APPEL:
			_udp.set_dest_address(_udp.get_packet_ip(), _udp.get_packet_port())
			_udp.put_packet(REPONSE.to_ascii_buffer())
	while _tcp.is_connection_available():
		var s := _tcp.take_connection()
		if _clients.size() < 8:
			_clients.append({"s": s, "n": 0, "p": _paquet})
	for c: Dictionary in _clients.duplicate():
		var s: StreamPeerTCP = c.s
		s.poll()
		if s.get_status() != StreamPeerTCP.STATUS_CONNECTED:
			_clients.erase(c)
		elif c.n < c.p.size():
			var r := s.put_partial_data(c.p.slice(c.n, c.n + 65536))
			c.n += r[1]
			if c.n >= c.p.size():
				donnee.emit(s.get_connected_host())


# --- Le téléphone ------------------------------------------------------------------

func cherche() -> void:
	arrete()
	_cherche = _udp.bind(0) == OK
	_udp.set_broadcast_enabled(true)
	_t = 0.0
	_cri = 0.0
	if not _cherche:
		rate.emit("Le Wi-Fi ne répond pas.")


## L'adresse de tout le réseau, et celle de chaque sous-réseau : selon les téléphones, l'une ou l'autre passe.
static func tout_le_monde() -> PackedStringArray:
	var l := PackedStringArray(["255.255.255.255"])
	for a in IP.get_local_addresses():
		var m := a.split(".")
		if m.size() == 4 and m[0] != "127":
			l.append("%s.%s.%s.255" % [m[0], m[1], m[2]])
	return l


func _process_cherche(dt: float) -> void:
	_t += dt
	if _prise == null:
		_cri -= dt
		if _cri <= 0.0:
			_cri = 0.7
			for a in (ou_crier if ou_crier.size() else tout_le_monde()):
				_udp.set_dest_address(a, PORT)
				_udp.put_packet(APPEL.to_ascii_buffer())
		while _prise == null and _udp.get_available_packet_count() > 0:
			var p := _udp.get_packet()
			if p.size() < 64 and p.get_string_from_ascii() == REPONSE:
				_prise = StreamPeerTCP.new()
				_prise.connect_to_host(_udp.get_packet_ip(), PORT)
				_lu = PackedByteArray()
	else:
		_prise.poll()
		var n := _prise.get_available_bytes() if _prise.get_status() == StreamPeerTCP.STATUS_CONNECTED else 0
		if n > 0:
			_lu.append_array(_prise.get_data(n)[1])
			_t = minf(_t, PATIENCE - 4.0)
		var fini := _lu.size() >= 12 and _lu.size() >= 12 + _lu.decode_u32(4)
		if fini or _lu.size() > Carte.MAX_OCTETS:
			var c := deballe(_lu)
			arrete()
			if c:
				recue.emit(c)
			else:
				rate.emit("La carte est arrivée abîmée. Réessaie.")
			return
		if _prise.get_status() in [StreamPeerTCP.STATUS_ERROR, StreamPeerTCP.STATUS_NONE]:
			_prise = null
	if _t > PATIENCE:
		arrete()
		rate.emit("Pas de PC trouvé. Sur le PC, laisse ouverte la fenêtre « Envoyer au téléphone », et vérifie que les deux sont sur le même Wi-Fi.")


func _process(dt: float) -> void:
	if _donne:
		_process_donne()
	elif _cherche:
		_process_cherche(dt)


func arrete() -> void:
	_donne = false
	_cherche = false
	_clients.clear()
	_tcp.stop()
	_udp.close()
	if _prise:
		_prise.disconnect_from_host()
	_prise = null


func _exit_tree() -> void:
	arrete()
