// Logique pure (aucun appel à Windows) : testée dans luciole/tests.
using System;
using System.Collections.Generic;
using System.IO;
using System.Linq;
using System.Runtime.Serialization;
using System.Runtime.Serialization.Json;

namespace Luciole
{
    /// <summary>Un réglage : le réglage général, ou celui d'un jeu.</summary>
    [DataContract]
    public class Profil
    {
        [DataMember] public string Nom = "";
        /// <summary>Nom du fichier du jeu (« jeu.exe »), vide pour le réglage général.</summary>
        [DataMember] public string Exe = "";
        [DataMember] public double Gamma = 1.4;   // 1 à 3
        [DataMember] public int Ombres = 20;      // 0 à 100
        [DataMember] public int Couleurs = 100;   // 50 à 200 %
        [DataMember] public bool CouperHdr;

        public void Borner()
        {
            Nom = Nom ?? ""; Exe = Exe ?? "";
            Gamma = double.IsNaN(Gamma) ? 1 : Math.Round(Math.Max(1, Math.Min(3, Gamma)), 2);
            Ombres = Math.Max(0, Math.Min(100, Ombres));
            Couleurs = Math.Max(50, Math.Min(200, Couleurs));
        }

        public Profil CopiePour(string nom, string exe) => new Profil
        { Nom = nom, Exe = exe, Gamma = Gamma, Ombres = Ombres, Couleurs = Couleurs, CouperHdr = CouperHdr };
    }

    public enum Portee { Partout = 0, JeuxSeulement = 1 }
    public enum Methode { Auto = 0, Gamma = 1, Filtre = 2 }

    [DataContract]
    public class Config
    {
        [DataMember] public bool Actif = true;
        [DataMember] public Portee Portee = Portee.Partout;
        [DataMember] public Methode Methode = Methode.Auto;
        [DataMember] public Profil General = new Profil { Nom = "Réglage général" };
        [DataMember] public List<Profil> Jeux = new List<Profil>();
        [DataMember] public bool AstuceVue;

        public Profil Trouver(string exe) => string.IsNullOrEmpty(exe) ? null
            : Jeux.FirstOrDefault(j => string.Equals(j.Exe, exe, StringComparison.OrdinalIgnoreCase));

        public void Reparer()
        {
            if (General == null) General = new Profil();
            General.Nom = "Réglage général"; General.Exe = "";
            Jeux = (Jeux ?? new List<Profil>()).Where(j => j != null && !string.IsNullOrEmpty(j.Exe))
                .GroupBy(j => j.Exe.ToLowerInvariant()).Select(g => g.First()).ToList();
            General.Borner();
            Jeux.ForEach(j => j.Borner());
            if (!Enum.IsDefined(typeof(Portee), Portee)) Portee = Portee.Partout;
            if (!Enum.IsDefined(typeof(Methode), Methode)) Methode = Methode.Auto;
        }
    }

    /// <summary>Ce qu'il faut remettre comme avant, même si Luciole a planté.</summary>
    [DataContract]
    public class Sauvegarde
    {
        /// <summary>Nom d'écran → rampe d'origine (base64 de 768 mots de 16 bits).</summary>
        [DataMember] public Dictionary<string, string> Rampes = new Dictionary<string, string>();
        /// <summary>Écrans dont Luciole a coupé le HDR.</summary>
        [DataMember] public List<string> Hdr = new List<string>();
        public bool Vide => Rampes.Count == 0 && Hdr.Count == 0;
    }

    public static class Json
    {
        static DataContractJsonSerializer Pour(Type t) => new DataContractJsonSerializer(t,
            new DataContractJsonSerializerSettings { UseSimpleDictionaryFormat = true });

        public static T Lire<T>(string chemin) where T : class
        {
            try { using (var f = File.OpenRead(chemin)) return (T)Pour(typeof(T)).ReadObject(f); }
            catch (Exception) { return null; }   // absent ou abîmé : on repart des valeurs par défaut
        }

        /// <summary>Écrit à côté puis remplace : une coupure ne laisse pas un fichier à moitié écrit.</summary>
        public static void Ecrire<T>(string chemin, T objet)
        {
            Directory.CreateDirectory(Path.GetDirectoryName(chemin));
            var tmp = chemin + ".tmp";
            using (var f = File.Create(tmp)) Pour(typeof(T)).WriteObject(f, objet);
            if (File.Exists(chemin)) File.Replace(tmp, chemin, null); else File.Move(tmp, chemin);
        }
    }

    public struct Decision
    {
        /// <summary>Le réglage à appliquer, ou null pour laisser l'image d'origine.</summary>
        public Profil Image;
        public bool CouperHdr;
    }

    public static class Choix
    {
        /// <param name="exeDevant">fichier de la fenêtre au premier plan</param>
        /// <param name="ouverts">fichiers des programmes en cours (minuscules)</param>
        /// <param name="apercu">profil en cours d'édition quand Luciole est au premier plan</param>
        public static Decision Decider(Config c, string exeDevant, ISet<string> ouverts, Profil apercu)
        {
            if (!c.Actif) return new Decision();
            var image = apercu ?? c.Trouver(exeDevant)
                ?? (c.Portee == Portee.Partout ? c.General : null);
            // Le HDR suit les jeux OUVERTS et non la fenêtre devant : changer de mode fait clignoter
            // l'écran, il ne faut pas le faire à chaque alt-tab.
            var lances = c.Jeux.Where(j => ouverts.Contains(j.Exe.ToLowerInvariant())).ToList();
            var hdr = lances.Count > 0 ? lances.Any(j => j.CouperHdr)
                : c.Portee == Portee.Partout && c.General.CouperHdr;
            return new Decision { Image = image, CouperHdr = hdr };
        }
    }

    public static class Courbe
    {
        /// <summary>Luminosité de sortie (0 à 1) pour une luminosité d'entrée. Toujours croissante.</summary>
        public static double Valeur(double x, double gamma, int ombres)
        {
            x = Math.Max(0, Math.Min(1, x));
            var y = Math.Pow(x, 1 / gamma);
            // « Ombres » relève surtout le bas de la courbe et ne touche presque pas les zones claires.
            y += ombres / 100.0 * 3 * y * Math.Pow(1 - y, 4);
            return Math.Max(0, Math.Min(1, y));
        }

        public static ushort[] Identite()
        {
            var r = new ushort[768];
            for (int i = 0; i < 768; i++) r[i] = (ushort)((i % 256) * 257);
            return r;
        }

        /// <summary>Rampe d'origine utilisable ? (certains pilotes rendent des zéros)</summary>
        public static bool Plausible(ushort[] r)
        {
            if (r == null || r.Length != 768) return false;
            for (int c = 0; c < 3; c++)
            {
                if (r[c * 256 + 255] < 0x4000) return false;
                for (int i = 1; i < 256; i++) if (r[c * 256 + i] < r[c * 256 + i - 1]) return false;
            }
            return true;
        }

        /// <summary>Rampe à envoyer à l'écran, par-dessus la calibration d'origine.</summary>
        /// <param name="force">0 = image d'origine, 1 = réglage complet</param>
        public static ushort[] Rampe(ushort[] origine, Profil p, double force = 1)
        {
            var r = new ushort[768];
            for (int i = 0; i < 256; i++)
            {
                var x = i / 255.0;
                var pos = (x + (Valeur(x, p.Gamma, p.Ombres) - x) * force) * 255;
                int bas = Math.Min(254, (int)pos);
                for (int c = 0; c < 3; c++)
                {
                    double a = origine[c * 256 + bas], b = origine[c * 256 + bas + 1];
                    r[c * 256 + i] = (ushort)Math.Round(a + (b - a) * (pos - bas));
                }
            }
            return r;
        }

        public static bool Neutre(Profil p) => p.Gamma <= 1.001 && p.Ombres == 0;

        /// <summary>
        /// Matrice 5×5 du filtre de Windows : saturation, et (si lumiere) une approximation de la courbe.
        /// Un filtre ne sait faire qu'une droite : gain + décalage.
        /// </summary>
        public static float[] Matrice(Profil p, bool lumiere)
        {
            double gain = 1, plus = 0;
            if (lumiere && !Neutre(p))
            {
                double f1 = Valeur(0.05, p.Gamma, p.Ombres), f2 = Valeur(0.6, p.Gamma, p.Ombres);
                plus = Math.Max(0, (f1 - 0.05 * (f2 - f1) / 0.55) / 2);
                gain = Math.Max(1, (Valeur(0.4, p.Gamma, p.Ombres) - plus) / 0.4);
            }
            double s = p.Couleurs / 100.0;
            double[] poids = { 0.2126, 0.7152, 0.0722 };
            var m = new float[25];
            for (int e = 0; e < 3; e++)          // lignes = entrées, colonnes = sorties
                for (int o = 0; o < 3; o++)
                    m[e * 5 + o] = (float)(gain * (poids[e] * (1 - s) + (e == o ? s : 0)));
            m[18] = 1; m[24] = 1;
            for (int o = 0; o < 3; o++) m[20 + o] = (float)plus;
            return m;
        }

        public static bool MatriceNeutre(float[] m)
        {
            for (int i = 0; i < 25; i++) if (Math.Abs(m[i] - (i % 6 == 0 ? 1 : 0)) > 0.0005) return false;
            return true;
        }

        public static string EnTexte(ushort[] r)
        {
            var o = new byte[r.Length * 2]; Buffer.BlockCopy(r, 0, o, 0, o.Length);
            return Convert.ToBase64String(o);
        }

        public static ushort[] DepuisTexte(string s)
        {
            try
            {
                var o = Convert.FromBase64String(s); var r = new ushort[768];
                if (o.Length != 1536) return null;
                Buffer.BlockCopy(o, 0, r, 0, 1536); return r;
            }
            catch (FormatException) { return null; }
        }
    }
}
