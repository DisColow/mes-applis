// Fenêtre principale, icône près de l'horloge et raccourcis clavier.
using System;
using System.Collections.Generic;
using System.Diagnostics;
using System.Drawing;
using System.IO;
using System.Linq;
using System.Windows.Forms;
using Microsoft.Win32;
using static Luciole.Theme;

namespace Luciole
{
    class Fenetre : Form
    {
        const string CleDemarrage = @"Software\Microsoft\Windows\CurrentVersion\Run";
        public static readonly uint MsgMontrer = OutilMessage();
        static uint OutilMessage() { try { return Natif.RegisterWindowMessage("Luciole.Montrer"); } catch (Exception) { return 0; } }

        readonly Moteur moteur; readonly Config config; readonly bool demo;
        readonly Timer horloge = new Timer { Interval = 500 }, enregistrer = new Timer { Interval = 800 };
        readonly NotifyIcon icone; readonly Bulle bulle = new Bulle();
        Profil profil; bool quitter, demarrerCache, remplissage;

        Interrupteur marche, hdr, demarrage; Texte etat, titreReglage, hdrEtat, hdrAide, alerte;
        Curseur gamma, ombres, couleurs; ListeProfils liste; Bouton partout, jeuxSeuls, retirer, debloquer, methode;
        readonly List<Bouton> modeles = new List<Bouton>();

        static readonly (string nom, double g, int o, int c)[] Modeles =
            { ("Aucun", 1, 0, 100), ("Léger", 1.2, 15, 105), ("Moyen", 1.5, 30, 110), ("Fort", 1.9, 50, 120), ("Vision de nuit", 2.4, 90, 125) };

        /// <param name="demo">captures d'écran : aucune action sur Windows</param>
        public Fenetre(Moteur moteur, Config config, bool cache, bool demo = false)
        {
            this.moteur = moteur; this.config = config; this.demo = demo; demarrerCache = cache;
            Text = "Luciole"; BackColor = Fond; ForeColor = Theme.Texte; Font = Police(13);
            FormBorderStyle = FormBorderStyle.FixedSingle; MaximizeBox = false; StartPosition = FormStartPosition.CenterScreen;
            AutoScaleMode = AutoScaleMode.None; ClientSize = new Size(S(940), S(640));
            using (var f = typeof(Fenetre).Assembly.GetManifestResourceStream("luciole.ico")) Icon = new Icon(f);
            Construire();
            profil = config.General;
            Remplir();
            if (demo) return;

            var menu = new ContextMenuStrip();
            menu.Items.Add("Ouvrir Luciole", null, (s, e) => Montrer());
            var mActif = menu.Items.Add("Activée", null, (s, e) => BasculerActif(false));
            menu.Items.Add("Quitter (remet l'image d'origine)", null, (s, e) => { quitter = true; Close(); });
            menu.Opening += (s, e) => ((ToolStripMenuItem)mActif).Checked = config.Actif;
            icone = new NotifyIcon { Icon = Icon, Text = "Luciole", ContextMenuStrip = menu, Visible = true };
            icone.MouseClick += (s, e) => { if (e.Button == MouseButtons.Left) Montrer(); };

            horloge.Tick += (s, e) => Tour();
            enregistrer.Tick += (s, e) => { enregistrer.Stop(); moteur.Enregistrer(); };
            SystemEvents.DisplaySettingsChanged += Affichage;
            SystemEvents.PowerModeChanged += Reveil;
            var h = Handle;   // crée la fenêtre tout de suite : les raccourcis marchent même si elle reste cachée
            Raccourcis();
            Tour(); horloge.Start();
        }

        // ---- Mise en page ----

        T Mettre<T>(Control parent, T c, double x, double y, double l = 0, double h = 0) where T : Control
        {
            c.Location = new Point(S(x), S(y));
            if (l > 0) c.Width = S(l);
            if (h > 0) c.Height = S(h);
            parent.Controls.Add(c); return c;
        }

        void Construire()
        {
            Mettre(this, new Texte("Luciole", 26, true) { BackColor = Fond }, 24, 14, 200, 36);
            etat = Mettre(this, new Texte("", 13, false, Doux) { BackColor = Fond }, 25, 50, 780, 22);
            marche = Mettre(this, new Interrupteur("Activer Luciole") { BackColor = Fond }, 852, 24, 64, 34);
            marche.Bascule += () => BasculerActif(false);

            // Image
            var c = Mettre(this, new Carte(), 24, 84, 530, 466);
            titreReglage = Mettre(c, new Texte("", 16, true), 22, 16, 486, 26);
            for (int i = 0; i < Modeles.Length; i++)
            {
                var m = Modeles[i];
                var b = Mettre(c, new Bouton(m.nom), new double[] { 22, 108, 184, 260, 336 }[i], 50, new double[] { 80, 70, 70, 70, 110 }[i], 32);
                b.Click += (s, e) => { profil.Gamma = m.g; profil.Ombres = m.o; profil.Couleurs = m.c; Modifie(); };
                modeles.Add(b);
            }
            gamma = Mettre(c, new Curseur("Gamma", "éclaircit toute l'image", 100, 300, 5, v => (v / 100.0).ToString("0.00")), 22, 98, 486);
            ombres = Mettre(c, new Curseur("Ombres", "éclaircit surtout les zones noires", 0, 100, 5, v => v + " %"), 22, 164, 486);
            couleurs = Mettre(c, new Curseur("Couleurs", "à monter si l'image devient fade", 50, 200, 5, v => v + " %"), 22, 230, 486);
            gamma.Change += () => { profil.Gamma = gamma.Valeur / 100.0; Modifie(); };
            ombres.Change += () => { profil.Ombres = ombres.Valeur; Modifie(); };
            couleurs.Change += () => { profil.Couleurs = couleurs.Valeur; Modifie(); };
            Mettre(c, new Texte("Mire : monte jusqu'à distinguer les 8 carrés, sans que le fond noir devienne gris.", 12, false, Doux), 22, 298, 486, 20);
            Mettre(c, new Mire(), 22, 320, 486, 62);
            alerte = Mettre(c, new Texte("", 12, false, Alerte), 22, 394, 350, 56);
            debloquer = Mettre(c, new Bouton("Débloquer") { Principal = true }, 388, 398, 120, 34);
            debloquer.Click += (s, e) => Debloquer();

            // HDR
            var d = Mettre(this, new Carte(), 570, 84, 346, 158);
            Mettre(d, new Texte("Couper le HDR", 16, true), 20, 16, 240, 26);
            hdr = Mettre(d, new Interrupteur("Couper le HDR"), 272, 14, 54, 30);
            hdr.Bascule += () => { profil.CouperHdr = hdr.Actif; Modifie(); };
            hdrEtat = Mettre(d, new Texte("", 13), 20, 50, 306, 42);
            hdrAide = Mettre(d, new Texte("", 12, false, Doux), 20, 98, 306, 52);

            // Jeux
            var j = Mettre(this, new Carte(), 570, 254, 346, 296);
            Mettre(j, new Texte("Où l'appliquer", 16, true), 20, 14, 240, 26);
            partout = Mettre(j, new Bouton("Partout"), 18, 46, 150, 32);
            jeuxSeuls = Mettre(j, new Bouton("Jeux de la liste"), 176, 46, 152, 32);
            partout.Click += (s, e) => { config.Portee = Portee.Partout; Modifie(); };
            jeuxSeuls.Click += (s, e) => { config.Portee = Portee.JeuxSeulement; Modifie(); };
            liste = Mettre(j, new ListeProfils(), 18, 88, 312, 154);
            liste.Choix += p => { profil = p; Remplir(); if (!demo) Tour(); };
            var ajouter = Mettre(j, new Bouton("+ Ajouter un jeu"), 18, 250, 150, 32);
            ajouter.Click += (s, e) => MenuAjout(ajouter);
            retirer = Mettre(j, new Bouton("Retirer"), 176, 250, 152, 32);
            retirer.Click += (s, e) => { config.Jeux.Remove(profil); profil = config.General; Modifie(); };

            // Bas de fenêtre
            Mettre(this, new Texte("En jeu, avec Ctrl + Alt :   Page ↑ / Page ↓  gamma    ·    Origine  marche/arrêt    ·    Fin  HDR    ·    Inser  ajouter le jeu", 13)
                { BackColor = Fond }, 24, 562, 892, 24);
            demarrage = Mettre(this, new Interrupteur("Lancer avec Windows") { BackColor = Fond }, 24, 596, 44, 25);
            demarrage.Actif = !demo && AuDemarrage();
            demarrage.Bascule += () => ReglerDemarrage(demarrage.Actif);
            Mettre(this, new Texte("Lancer avec Windows", 13) { BackColor = Fond }, 76, 599, 200, 22);
            methode = Mettre(this, new Bouton("") { BackColor = Fond }, 676, 594, 240, 32);
            methode.Click += (s, e) => { config.Methode = (Methode)(((int)config.Methode + 1) % 3); moteur?.ToutRenvoyer(); Modifie(); };
        }

        void Remplir()
        {
            if (remplissage) return;
            remplissage = true;
            marche.Actif = config.Actif;
            titreReglage.Text = profil == config.General ? "Image : réglage général" : "Image : " + profil.Nom;
            gamma.Valeur = (int)Math.Round(profil.Gamma * 100); ombres.Valeur = profil.Ombres; couleurs.Valeur = profil.Couleurs;
            for (int i = 0; i < modeles.Count; i++)
            {
                modeles[i].Choisi = Math.Abs(Modeles[i].g - profil.Gamma) < 0.01 && Modeles[i].o == profil.Ombres && Modeles[i].c == profil.Couleurs;
                modeles[i].Invalidate();
            }
            hdr.Actif = profil.CouperHdr;
            partout.Choisi = config.Portee == Portee.Partout; jeuxSeuls.Choisi = !partout.Choisi;
            partout.Invalidate(); jeuxSeuls.Invalidate();
            liste.Profils = new[] { config.General }.Concat(config.Jeux).ToList();
            liste.Montrer(profil);
            retirer.Enabled = profil != config.General;
            methode.Text = "Méthode : " + (config.Methode == Methode.Auto ? "automatique" : config.Methode == Methode.Gamma ? "courbe gamma" : "filtre Windows");
            Actualiser(moteur?.Ecrans ?? new List<Ecran>());
            remplissage = false;
        }

        /// <summary>Textes qui dépendent de l'écran et du jeu en cours.</summary>
        public void Actualiser(List<Ecran> ecrans)
        {
            var image = moteur?.ImageActive ?? (demo ? profil : null);
            liste.Actif = image; liste.Invalidate();
            etat.Text = !config.Actif ? "En pause : l'image est celle d'origine."
                : image == null ? "En attente : aucun jeu de la liste au premier plan."
                : "Active : " + (image == config.General ? "réglage général" : image.Nom) + (moteur != null && moteur.FiltreUtilise ? " (par le filtre Windows)" : "");
            var actifs = ecrans.Where(e => e.HdrActif).Select(e => e.Nom).ToList();
            hdrEtat.Text = actifs.Count > 0 ? "HDR allumé : " + string.Join(", ", actifs)
                : ecrans.Any(e => e.HdrPossible) ? "HDR éteint" : "Aucun écran compatible HDR détecté";
            hdrEtat.ForeColor = actifs.Count > 0 ? Jaune : Theme.Texte;
            hdrAide.Text = profil != config.General
                ? "Coupé tant que ce jeu est ouvert, puis remis. S'il était déjà lancé, relance-le."
                : config.Portee == Portee.JeuxSeulement ? "Sans effet ici : choisis « Partout », ou coupe-le jeu par jeu."
                : "Coupé dans Windows tant que Luciole tourne, puis remis. Relance les jeux déjà ouverts.";
            bool limite = moteur != null && moteur.Limite;
            debloquer.Visible = limite;
            alerte.Text = moteur != null && moteur.Erreur != "" ? moteur.Erreur
                : limite ? "Windows bride la correction : elle est appliquée en partie. Débloque-la une fois pour toutes, puis redémarre le PC."
                : moteur != null && moteur.FiltreUtilise ? "Méthode « filtre » (HDR allumé ou courbe refusée) : moins fine, les blancs peuvent saturer. Coupe le HDR pour un meilleur rendu." : "";
        }

        // ---- Actions ----

        void Modifie()
        {
            profil.Borner(); Remplir();
            if (demo) return;
            enregistrer.Stop(); enregistrer.Start();
            Tour();
        }

        void Tour()
        {
            moteur.Apercu = profil;
            if (moteur.Tour()) Actualiser(moteur.Ecrans);
        }

        void Affichage(object s, EventArgs e) => moteur.ToutRenvoyer();
        void Reveil(object s, PowerModeChangedEventArgs e) { if (e.Mode == PowerModes.Resume) moteur.ToutRenvoyer(); }

        void BasculerActif(bool dire)
        {
            config.Actif = !config.Actif; Modifie();
            if (dire) Dire(config.Actif ? "Luciole activée" : "Image d'origine", config.Actif ? "" : "Ctrl + Alt + Origine pour la rallumer");
        }

        void Dire(string t, string d)
        {
            Screen e;
            try { e = Screen.FromHandle(Natif.GetForegroundWindow()); } catch (Exception) { e = Screen.PrimaryScreen; }
            bulle.Dire(t, d, e);
        }

        static readonly Keys[] Touches = { Keys.PageUp, Keys.PageDown, Keys.Home, Keys.End, Keys.Insert };

        void Raccourcis()
        {
            var pris = new List<string>();
            for (int i = 0; i < Touches.Length; i++)
                if (!Natif.RegisterHotKey(Handle, i + 1, 0x1 | 0x2 /* Alt + Ctrl */, (uint)Touches[i]))
                    pris.Add(new[] { "Page ↑", "Page ↓", "Origine", "Fin", "Inser" }[i]);
            if (pris.Count > 0) icone.ShowBalloonTip(5000, "Luciole", "Raccourci déjà pris par un autre logiciel : Ctrl + Alt + " + string.Join(", ", pris), ToolTipIcon.Warning);
        }

        void Raccourci(int id)
        {
            if (id == 3) { BasculerActif(true); return; }
            Tour();
            if (id == 5) { AjouterDevant(); return; }
            if (!config.Actif) { Dire("Luciole est en pause", "Ctrl + Alt + Origine pour l'activer"); return; }
            var p = moteur.ImageActive;
            if (p == null) { Dire("Jeu pas dans la liste", "Ctrl + Alt + Inser pour l'ajouter"); return; }
            if (id == 4) p.CouperHdr = !p.CouperHdr;
            else p.Gamma += id == 1 ? 0.1 : -0.1;
            p.Borner(); profil = p; Modifie();
            if (id == 4) Dire(p.CouperHdr ? "HDR coupé" : "HDR laissé au jeu", "Relance le jeu si l'image est bizarre");
            else Dire("Gamma " + p.Gamma.ToString("0.0"), (p == config.General ? "Réglage général" : p.Nom) + (moteur.Limite ? " · bridé par Windows" : ""));
        }

        void AjouterDevant()
        {
            var exe = moteur.ExeDevant;
            if (exe == "" || exe.Equals("explorer.exe", StringComparison.OrdinalIgnoreCase)) { Dire("Aucun jeu reconnu", "Ajoute-le depuis la fenêtre de Luciole"); return; }
            Ajouter(exe, Path.GetFileNameWithoutExtension(exe));
            Dire(profil.Nom, "Ce jeu a maintenant son propre réglage");
        }

        void Ajouter(string exe, string nom)
        {
            var p = config.Trouver(exe);
            if (p == null) config.Jeux.Add(p = config.General.CopiePour(nom, exe));
            profil = p; Modifie();
        }

        void MenuAjout(Control sous)
        {
            var m = new ContextMenuStrip();
            foreach (var p in Process.GetProcesses())
                using (p)
                {
                    IntPtr f = IntPtr.Zero; string titre = "";
                    try { f = p.MainWindowHandle; titre = p.MainWindowTitle; } catch (InvalidOperationException) { }
                    if (f == IntPtr.Zero || titre == "") continue;
                    uint pid; var exe = Natif.ExeDe(f, out pid);
                    if (exe == "") exe = p.ProcessName + ".exe";
                    if (pid == Process.GetCurrentProcess().Id || exe.Equals("explorer.exe", StringComparison.OrdinalIgnoreCase)) continue;
                    if (titre.Length > 45) titre = titre.Substring(0, 44) + "…";
                    m.Items.Add(new ToolStripMenuItem((titre + "   (" + exe + ")").Replace("&", "&&"), null, (s, e) => Ajouter(exe, titre)));
                }
            if (m.Items.Count == 0) m.Items.Add(new ToolStripMenuItem("Aucun programme ouvert") { Enabled = false });
            m.Items.Add(new ToolStripSeparator());
            m.Items.Add("Choisir le fichier .exe du jeu…", null, (s, e) =>
            {
                using (var d = new OpenFileDialog { Filter = "Jeux (*.exe)|*.exe", Title = "Le fichier du jeu" })
                    if (d.ShowDialog(this) == DialogResult.OK) Ajouter(Path.GetFileName(d.FileName), Path.GetFileNameWithoutExtension(d.FileName));
            });
            m.Show(sous, 0, sous.Height);
        }

        void Debloquer()
        {
            try
            {
                using (var p = Process.Start(new ProcessStartInfo(Application.ExecutablePath, "--debloquer") { Verb = "runas", UseShellExecute = true }))
                {
                    p.WaitForExit();
                    MessageBox.Show(this, p.ExitCode == 0 ? "C'est débloqué. Redémarre le PC pour que Windows en tienne compte."
                        : "Le déblocage a échoué.", "Luciole", MessageBoxButtons.OK, p.ExitCode == 0 ? MessageBoxIcon.Information : MessageBoxIcon.Warning);
                }
            }
            catch (System.ComponentModel.Win32Exception) { }   // demande d'administrateur refusée
        }

        static bool AuDemarrage()
        {
            using (var k = Registry.CurrentUser.OpenSubKey(CleDemarrage)) return k?.GetValue("Luciole") != null;
        }

        void ReglerDemarrage(bool oui)
        {
            if (demo) return;
            using (var k = Registry.CurrentUser.CreateSubKey(CleDemarrage))
                if (oui) k.SetValue("Luciole", "\"" + Application.ExecutablePath + "\" --demarrage"); else k.DeleteValue("Luciole", false);
        }

        void Montrer()
        {
            demarrerCache = false; Show(); WindowState = FormWindowState.Normal; Activate(); Natif.SetForegroundWindow(Handle);
        }

        // ---- Fenêtre ----

        protected override void SetVisibleCore(bool v) => base.SetVisibleCore(v && !demarrerCache);
        protected override void OnHandleCreated(EventArgs e) { base.OnHandleCreated(e); Natif.BarreSombre(Handle); }

        protected override void WndProc(ref Message m)
        {
            if (m.Msg == 0x312) Raccourci(m.WParam.ToInt32());
            else if (MsgMontrer != 0 && m.Msg == MsgMontrer) Montrer();
            base.WndProc(ref m);
        }

        protected override void OnFormClosing(FormClosingEventArgs e)
        {
            if (!demo && !quitter && e.CloseReason == CloseReason.UserClosing)
            {
                e.Cancel = true; Hide();
                if (!config.AstuceVue)
                {
                    config.AstuceVue = true; moteur.Enregistrer();
                    icone.ShowBalloonTip(5000, "Luciole reste active", "Elle est près de l'horloge. Clic droit puis Quitter pour l'arrêter.", ToolTipIcon.Info);
                }
            }
            base.OnFormClosing(e);
        }

        protected override void OnFormClosed(FormClosedEventArgs e)
        {
            if (!demo)
            {
                horloge.Stop(); enregistrer.Stop();
                SystemEvents.DisplaySettingsChanged -= Affichage; SystemEvents.PowerModeChanged -= Reveil;
                for (int i = 1; i <= Touches.Length; i++) Natif.UnregisterHotKey(Handle, i);
                moteur.Enregistrer(); icone.Visible = false;
            }
            base.OnFormClosed(e);
        }
    }
}
