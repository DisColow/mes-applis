from conftest import needs_ffmpeg

from clap import media


def probe_data(fmt, streams, duration="5.0"):
    return {"format": {"format_name": fmt, "duration": duration}, "streams": streams}


def test_video_mp4_lisible_directement():
    info = media.parse_probe("a.mp4", probe_data("mov,mp4,m4a,3gp,3g2,mj2", [
        {"codec_type": "video", "codec_name": "h264", "width": 1920, "height": 1080, "avg_frame_rate": "30000/1001", "pix_fmt": "yuv420p"},
        {"codec_type": "audio", "codec_name": "aac"}]))
    assert info["kind"] == "video" and info["has_audio"] and not info["needs_proxy"]
    assert info["fps"] == 29.97 and (info["width"], info["height"]) == (1920, 1080)


def test_formats_a_convertir_pour_l_apercu():
    avi = media.parse_probe("a.avi", probe_data("avi", [{"codec_type": "video", "codec_name": "mpeg4", "width": 640, "height": 480}]))
    ac3 = media.parse_probe("a.mp4", probe_data("mov,mp4,m4a,3gp,3g2,mj2", [
        {"codec_type": "video", "codec_name": "h264", "width": 640, "height": 480},
        {"codec_type": "audio", "codec_name": "ac3"}]))
    wma = media.parse_probe("a.wma", probe_data("asf", [{"codec_type": "audio", "codec_name": "wmav2"}]))
    assert avi["needs_proxy"] and ac3["needs_proxy"] and wma["needs_proxy"]


def test_video_de_telephone_en_portrait():
    info = media.parse_probe("a.mp4", probe_data("mov,mp4,m4a,3gp,3g2,mj2", [
        {"codec_type": "video", "codec_name": "h264", "width": 1920, "height": 1080,
         "side_data_list": [{"rotation": -90}]}]))
    assert (info["width"], info["height"]) == (1080, 1920)


def test_mp3_avec_pochette_reste_un_son():
    info = media.parse_probe("a.mp3", probe_data("mp3", [
        {"codec_type": "audio", "codec_name": "mp3"},
        {"codec_type": "video", "codec_name": "mjpeg", "disposition": {"attached_pic": 1}}]))
    assert info["kind"] == "audio" and not info["has_video"]


def test_image():
    info = media.parse_probe("a.png", probe_data("png_pipe", [{"codec_type": "video", "codec_name": "png", "width": 10, "height": 20}], duration=None))
    assert info["kind"] == "image" and info["duration"] == 0 and not info["has_audio"]


@needs_ffmpeg
def test_analyse_de_vrais_fichiers(samples):
    v = media.probe(str(samples / "clip.mp4"))
    assert v["kind"] == "video" and v["has_audio"] and abs(v["duration"] - 3) < 0.1
    assert not v["needs_proxy"]
    assert media.probe(str(samples / "photo.png"))["kind"] == "image"
    assert media.probe(str(samples / "musique.mp3"))["kind"] == "audio"
    avi = media.probe(str(samples / "ancien.avi"))
    assert avi["needs_proxy"]
    assert media.make_thumb(v).exists()
    assert media.make_wave(v).exists()
    proxy = media.make_proxy(avi)
    assert proxy and proxy.exists() and media.probe(str(proxy))["needs_proxy"] is False


@needs_ffmpeg
def test_fichier_non_media(samples):
    import pytest
    with pytest.raises(media.MediaError):
        media.probe(str(samples / "texte.txt"))
