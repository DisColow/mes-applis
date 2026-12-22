using System;
using System.Collections.Generic;
using System.IO;
using System.Linq;
using Luciole;
using Xunit;

public class CourbeTests
{
    public static IEnumerable<object[]> Reglages() =>
        from g in new[] { 1.0, 1.4, 2.0, 3.0 } from o in new[] { 0, 20, 50, 100 } select new object[] { g, o };

    [Theory, MemberData(nameof(Reglages))]
    public void Rampe_croissante_qui_garde_noir_et_blanc(double g, int o)
    {
        var r = Courbe.Rampe(Courbe.Identite(), new Profil { Gamma = g, Ombres = o });
        Assert.True(Courbe.Plausible(r));
        Assert.Equal(0, r[0]); Assert.Equal(65535, r[255]);
        for (int i = 0; i < 256; i++) Assert.True(r[i] >= i * 257 - 1);
    }

    [Fact]
    public void Reglage_neutre_ne_change_rien()
    {
        var p = new Profil { Gamma = 1, Ombres = 0, Couleurs = 100 };
        Assert.Equal(Courbe.Identite(), Courbe.Rampe(Courbe.Identite(), p));
        Assert.True(Courbe.MatriceNeutre(Courbe.Matrice(p, true)));
    }

    [Fact]
    public void Calibration_d_origine_conservee()
    {
        var o = Courbe.Identite(); for (int i = 512; i < 768; i++) o[i] = (ushort)(o[i] * 0.9);
        Assert.Equal(o, Courbe.Rampe(o, new Profil { Gamma = 2 }, 0));
        Assert.Equal(o[767], Courbe.Rampe(o, new Profil { Gamma = 2 })[767]);
    }

    [Fact]
    public void Ombres_agissent_surtout_en_bas()
    {
        double Gain(double x) => Courbe.Valeur(x, 1, 50) - x;
        Assert.True(Gain(0.1) > 0.05); Assert.True(Gain(0.8) < 0.01);
    }

    [Fact]
    public void Filtre_eclaircit_les_noirs_et_la_saturation_garde_les_gris()
    {
        var m = Courbe.Matrice(new Profil { Gamma = 1.8, Ombres = 30 }, true);
        double Gris(float[] k, double x) => x * (k[0] + k[5] + k[10]) + k[20];
        Assert.True(Gris(m, 0.1) > 0.15);
        var s = Courbe.Matrice(new Profil { Gamma = 1, Ombres = 0, Couleurs = 160 }, true);
        Assert.Equal(0.5, Gris(s, 0.5), 3);
    }

    [Fact]
    public void Rampes_illisibles_refusees()
    {
        Assert.False(Courbe.Plausible(new ushort[768])); Assert.False(Courbe.Plausible(null));
        Assert.Null(Courbe.DepuisTexte("pas du base64 !")); Assert.Null(Courbe.DepuisTexte("AAAA"));
        Assert.Equal(Courbe.Identite(), Courbe.DepuisTexte(Courbe.EnTexte(Courbe.Identite())));
    }
}

public class ChoixTests
{
    readonly Profil jeu = new Profil { Nom = "Jeu", Exe = "Jeu.exe", CouperHdr = true };
    Config C(Portee p) => new Config { Portee = p, Jeux = { jeu } };
    static readonly HashSet<string> Rien = new(), Lance = new() { "jeu.exe" };

    [Fact]
    public void Le_jeu_devant_prend_son_reglage()
    {
        var c = C(Portee.Partout);
        Assert.Same(jeu, Choix.Decider(c, "JEU.EXE", Lance, null).Image);
        Assert.Same(c.General, Choix.Decider(c, "autre.exe", Lance, null).Image);
        Assert.Null(Choix.Decider(C(Portee.JeuxSeulement), "autre.exe", Lance, null).Image);
    }

    [Fact]
    public void Le_hdr_suit_le_jeu_ouvert_meme_en_arriere_plan()
    {
        Assert.True(Choix.Decider(C(Portee.JeuxSeulement), "autre.exe", Lance, null).CouperHdr);
        Assert.False(Choix.Decider(C(Portee.JeuxSeulement), "autre.exe", Rien, null).CouperHdr);
    }

    [Fact]
    public void Un_jeu_peut_garder_le_hdr_coupe_partout_ailleurs()
    {
        var c = C(Portee.Partout); c.General.CouperHdr = true; jeu.CouperHdr = false;
        Assert.False(Choix.Decider(c, "jeu.exe", Lance, null).CouperHdr);
        Assert.True(Choix.Decider(c, "", Rien, null).CouperHdr);
    }

    [Fact]
    public void En_pause_rien_ne_s_applique()
    {
        var c = C(Portee.Partout); c.Actif = false; c.General.CouperHdr = true;
        var d = Choix.Decider(c, "jeu.exe", Lance, jeu);
        Assert.Null(d.Image); Assert.False(d.CouperHdr);
    }
}

public class FichierTests
{
    [Fact]
    public void Aller_retour_et_fichier_abime()
    {
        var f = Path.Combine(Directory.CreateTempSubdirectory().FullName, "sous", "r.json");
        Assert.Null(Json.Lire<Config>(f));
        var c = new Config { Portee = Portee.JeuxSeulement, Jeux = { new Profil { Nom = "É", Exe = "a.exe", Gamma = 1.7 } } };
        Json.Ecrire(f, c); Json.Ecrire(f, c);
        var l = Json.Lire<Config>(f);
        Assert.Equal(1.7, l.Trouver("A.EXE").Gamma); Assert.Equal(Portee.JeuxSeulement, l.Portee);
        var s = new Sauvegarde { Hdr = { "x" } }; s.Rampes[@"\\.\DISPLAY1"] = "abc";
        Json.Ecrire(f, s); Assert.Equal("abc", Json.Lire<Sauvegarde>(f).Rampes[@"\\.\DISPLAY1"]);
        File.WriteAllText(f, "{ pas du json"); Assert.Null(Json.Lire<Config>(f));
    }

    [Fact]
    public void Valeurs_absurdes_ramenees_dans_les_bornes()
    {
        var c = new Config { General = null, Methode = (Methode)9, Jeux = { null, new Profil { Exe = "a.exe", Gamma = 99, Ombres = -5 }, new Profil { Exe = "A.exe" } } };
        c.Reparer();
        Assert.NotNull(c.General); Assert.Single(c.Jeux); Assert.Equal(3, c.Jeux[0].Gamma); Assert.Equal(0, c.Jeux[0].Ombres);
        Assert.Equal(Methode.Auto, c.Methode);
    }
}
