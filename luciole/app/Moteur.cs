// Applique les réglages à l'écran, surveille les jeux, et remet tout comme avant.
using System;
using System.Collections.Generic;
using System.Diagnostics;
using System.IO;
using System.Linq;

namespace Luciole
{
    class Moteur
    {
        public static string Dossier => Environment.GetEnvironmentVariable("LUCIOLE_DATA_DIR") ??
            Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData), "Luciole");
        static string FichierConfig => Path.Combine(Dossier, "reglages.json");
        static string FichierSauvegarde => Path.Combine(Dossier, "a-restaurer.json");

        public Config Config { get; }
        public List<Ecran> Ecrans { get; private set; } = new List<Ecran>();
        /// <summary>Profil sélectionné dans la fenêtre de Luciole, montré en direct quand elle est devant.</summary>
        public Profil Apercu;
        public Profil ImageActive { get; private set; }
        public string ExeDevant { get; private set; } = "";
        /// <summary>Windows limite la correction (déblocage possible).</summary>
        public bool Limite { get; private set; }
        public bool FiltreUtilise { get; private set; }
        public string Erreur { get; private set; } = "";

        readonly Sauvegarde sauvegarde = new Sauvegarde();
        readonly Dictionary<string, ushort[]> origines = new Dictionary<string, ushort[]>();
        readonly Dictionary<string, ushort[]> relues = new Dictionary<string, ushort[]>();
        readonly Dictionary<string, int> essaisHdr = new Dictionary<string, int>();
        readonly HashSet<string> rampeRefusee = new HashSet<string>();
        string signature = "";
        float[] matriceActive;
        bool renvoyerFiltre;
        ISet<string> ouverts = new HashSet<string>();
        int tours;
        bool hdrVoulu;

        public Moteur()
        {
            RestaurerApresPlantage();
            Config = Json.Lire<Config>(FichierConfig) ?? new Config();
            Config.Reparer();
        }

        public void Enregistrer()
        {
            try { Json.Ecrire(FichierConfig, Config); }
            catch (Exception e) when (e is IOException || e is UnauthorizedAccessException) { Erreur = "Réglages non enregistrés : " + e.Message; }
        }

        /// <summary>À appeler deux fois par seconde. Rend vrai si l'affichage de Luciole doit changer.</summary>
        public bool Tour()
        {
            uint pid;
            var exe = Natif.ExeDe(Natif.GetForegroundWindow(), out pid);
            bool moi = pid == Process.GetCurrentProcess().Id;
            if (!moi) ExeDevant = exe;
            if (tours++ % 2 == 0)
            {
                Ecrans = Natif.Ecrans();
                if (Config.Jeux.Count > 0) ouverts = ProgrammesOuverts();
            }
            return Appliquer(Choix.Decider(Config, exe, ouverts, moi ? Apercu : null));
        }

        static ISet<string> ProgrammesOuverts()
        {
            var s = new HashSet<string>();
            foreach (var p in Process.GetProcesses()) using (p) s.Add(p.ProcessName.ToLowerInvariant() + ".exe");
            return s;
        }

        /// <summary>Oublie ce qui a été envoyé : à appeler quand Windows réinitialise l'affichage.</summary>
        public void ToutRenvoyer() { signature = ""; relues.Clear(); rampeRefusee.Clear(); tours = 0; renvoyerFiltre = true; }

        bool Appliquer(Decision d)
        {
            var avant = Etat();
            GererHdr(d.CouperHdr);
            ImageActive = d.Image;
            var p = d.Image;
            bool lumiere = p != null && !Courbe.Neutre(p);

            // La rampe gamma est la plus fidèle, mais Windows ne la garantit pas en HDR : on passe
            // alors par le filtre. Idem si le pilote refuse la rampe.
            bool filtre = lumiere && (Config.Methode == Methode.Filtre || Config.Methode == Methode.Auto && Ecrans.Any(e => e.HdrActif));
            if (lumiere && !filtre)
            {
                bool ok = EnvoyerRampes(p);
                if (!ok && Config.Methode == Methode.Auto) filtre = true;
                Erreur = ok || filtre ? "" : "Ta carte graphique refuse la correction gamma : essaie la méthode « Filtre ».";
            }
            else if (!lumiere) Erreur = "";
            if (!lumiere || filtre) RendreRampes();

            FiltreUtilise = filtre;
            var m = p == null ? null : Courbe.Matrice(p, filtre);
            if (m != null && Courbe.MatriceNeutre(m)) m = null;
            EnvoyerFiltre(m);
            return Etat() != avant;
        }

        string Etat() => string.Join("|", ImageActive?.Nom, ImageActive?.Exe, Limite, FiltreUtilise, Erreur, ExeDevant,
            string.Join(",", Ecrans.Select(e => e.Nom + e.HdrPossible + e.HdrActif)));

        // ---- Rampe gamma ----

        bool EnvoyerRampes(Profil p)
        {
            var sig = p.Gamma + "/" + p.Ombres;
            bool change = sig != signature, auMoinsUn = false;
            if (change) { Limite = false; rampeRefusee.Clear(); }
            foreach (var e in Ecrans.Where(x => x.Gdi != "").GroupBy(x => x.Gdi).Select(g => g.First()))
            {
                if (rampeRefusee.Contains(e.Gdi)) continue;
                var actuelle = Natif.LireRampe(e.Gdi);
                // Beaucoup de jeux remettent la rampe à zéro au lancement : on la compare à la dernière envoyée.
                ushort[] derniere;
                if (!change && actuelle != null && relues.TryGetValue(e.Gdi, out derniere) && derniere.SequenceEqual(actuelle)) { auMoinsUn = true; continue; }
                if (!origines.ContainsKey(e.Gdi))
                {
                    origines[e.Gdi] = Courbe.Plausible(actuelle) ? actuelle : Courbe.Identite();
                    sauvegarde.Rampes[e.Gdi] = Courbe.EnTexte(origines[e.Gdi]);
                    NoterSauvegarde();   // avant de toucher à l'écran
                }
                if (EnvoyerAuPlusFort(e.Gdi, p))
                {
                    auMoinsUn = true;
                    relues[e.Gdi] = Natif.LireRampe(e.Gdi);
                }
                else rampeRefusee.Add(e.Gdi);
            }
            signature = sig;
            return auMoinsUn;
        }

        /// <summary>Windows refuse les rampes trop fortes sans déblocage : on cherche la plus forte acceptée.</summary>
        bool EnvoyerAuPlusFort(string gdi, Profil p)
        {
            var o = origines[gdi];
            if (Natif.EcrireRampe(gdi, Courbe.Rampe(o, p))) return true;
            if (!Natif.EcrireRampe(gdi, o)) return false;
            double bas = 0, haut = 1;
            for (int i = 0; i < 7; i++)
            {
                var milieu = (bas + haut) / 2;
                if (Natif.EcrireRampe(gdi, Courbe.Rampe(o, p, milieu))) bas = milieu; else haut = milieu;
            }
            Limite = true;
            return Natif.EcrireRampe(gdi, Courbe.Rampe(o, p, bas));
        }

        void RendreRampes()
        {
            Limite = false; signature = ""; relues.Clear();
            if (origines.Count == 0) return;
            foreach (var o in origines) Natif.EcrireRampe(o.Key, o.Value);
            origines.Clear(); sauvegarde.Rampes.Clear();
            NoterSauvegarde();
        }

        // ---- Filtre ----

        void EnvoyerFiltre(float[] m)
        {
            if (m == null)
            {
                if (matriceActive != null) { Natif.FinFiltre(); matriceActive = null; }
                return;
            }
            if (!renvoyerFiltre && matriceActive != null && matriceActive.SequenceEqual(m)) return;
            if (Natif.Filtre(m)) { matriceActive = m; renvoyerFiltre = false; }
            else Erreur = "Windows refuse le filtre de couleurs (la Loupe ou un autre filtre est peut-être actif).";
        }

        // ---- HDR ----

        void GererHdr(bool couper)
        {
            if (couper != hdrVoulu) { essaisHdr.Clear(); hdrVoulu = couper; }
            bool change = false;
            foreach (var e in Ecrans)
            {
                int n; essaisHdr.TryGetValue(e.Cle, out n);
                // Trois essais au plus : si un jeu (ou toi) le rallume sans arrêt, on ne se bat pas.
                if (couper && e.HdrActif && n < 3)
                {
                    essaisHdr[e.Cle] = n + 1;
                    if (!sauvegarde.Hdr.Contains(e.Cle)) { sauvegarde.Hdr.Add(e.Cle); NoterSauvegarde(); }
                    change |= Natif.MettreHdr(e, false);
                }
                else if (!couper && sauvegarde.Hdr.Contains(e.Cle))
                {
                    if (e.HdrActif || Natif.MettreHdr(e, true) || n >= 3) { sauvegarde.Hdr.Remove(e.Cle); NoterSauvegarde(); change = true; }
                    else essaisHdr[e.Cle] = n + 1;
                }
            }
            if (change) { Ecrans = Natif.Ecrans(); signature = ""; relues.Clear(); }
        }

        // ---- Remise en état ----

        void NoterSauvegarde()
        {
            try
            {
                if (sauvegarde.Vide) File.Delete(FichierSauvegarde);
                else Json.Ecrire(FichierSauvegarde, sauvegarde);
            }
            catch (Exception e) when (e is IOException || e is UnauthorizedAccessException) { }
        }

        public void ToutRemettre()
        {
            Ecrans = Natif.Ecrans();
            GererHdr(false);
            RendreRampes();
            EnvoyerFiltre(null);
        }

        public static void RestaurerApresPlantage()
        {
            var s = Json.Lire<Sauvegarde>(FichierSauvegarde);
            if (s == null) return;
            foreach (var r in s.Rampes ?? new Dictionary<string, string>())
                Natif.EcrireRampe(r.Key, Courbe.DepuisTexte(r.Value) ?? Courbe.Identite());
            foreach (var e in Natif.Ecrans())
                if (s.Hdr != null && s.Hdr.Contains(e.Cle) && !e.HdrActif) Natif.MettreHdr(e, true);
            try { File.Delete(FichierSauvegarde); } catch (IOException) { }
        }

        /// <summary>Secours (--restaurer) : image d'origine sur tous les écrans.</summary>
        public static void Secours()
        {
            RestaurerApresPlantage();
            foreach (var e in Natif.Ecrans()) if (e.Gdi != "") Natif.EcrireRampe(e.Gdi, Courbe.Identite());
        }
    }
}
