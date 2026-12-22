using System;
using System.Collections.Generic;
using System.Drawing;
using System.IO;
using System.Linq;
using System.Text;
using System.Threading;
using System.Windows.Forms;
using Microsoft.Win32;

namespace Luciole
{
    static class Programme
    {
        [STAThread]
        static int Main(string[] args)
        {
            Application.EnableVisualStyles();
            Application.SetCompatibleTextRenderingDefault(false);
            var action = args.FirstOrDefault() ?? "";
            if (action == "--capture") { Theme.Echelle = 2; Capturer(args[1]); return 0; }
            using (var g = Graphics.FromHwnd(IntPtr.Zero)) Theme.Echelle = Math.Max(1, g.DpiX / 96);
            // Petit écran ou zoom élevé : la fenêtre (940 × 640 plus sa bordure) doit toujours tenir en entier.
            var place = Screen.PrimaryScreen.WorkingArea;
            Theme.Echelle = Math.Min(Theme.Echelle, Math.Min(place.Width / 960f, place.Height / 685f));
            if (action == "--debloquer") return Debloquer();
            if (action == "--restaurer") { Moteur.Secours(); return 0; }
            if (action == "--selftest") return Autotest(args[1]);

            bool premier;
            using (new Mutex(true, "Luciole.Instance", out premier))
            {
                if (!premier) { Natif.PostMessage((IntPtr)0xFFFF, Fenetre.MsgMontrer, IntPtr.Zero, IntPtr.Zero); return 0; }
                var moteur = new Moteur();
                // Quoi qu'il arrive, l'écran doit retrouver son image d'origine.
                AppDomain.CurrentDomain.UnhandledException += (s, e) => moteur.ToutRemettre();
                try { Application.Run(new Contexte(new Fenetre(moteur, moteur.Config, action == "--demarrage"))); }
                finally { moteur.ToutRemettre(); }
            }
            return 0;
        }

        /// <summary>Permet de démarrer sans montrer la fenêtre.</summary>
        class Contexte : ApplicationContext
        {
            public Contexte(Form f) { f.FormClosed += (s, e) => ExitThread(); f.Show(); }
        }

        /// <summary>Lève la limite de Windows sur la force de la rampe gamma (droits administrateur).</summary>
        static int Debloquer()
        {
            try
            {
                using (var hklm = RegistryKey.OpenBaseKey(RegistryHive.LocalMachine, RegistryView.Registry64))
                using (var k = hklm.CreateSubKey(@"SOFTWARE\Microsoft\Windows NT\CurrentVersion\ICM"))
                    k.SetValue("GdiIcmGammaRange", 256, RegistryValueKind.DWord);
                return 0;
            }
            catch (Exception) { return 1; }
        }

        /// <summary>Vérifie l'exe sur un vrai Windows, sans laisser de trace à l'écran.</summary>
        static int Autotest(string fichier)
        {
            var t = new StringBuilder(); bool ok = true;
            Action<string, Func<string>> essai = (nom, f) =>
            {
                try { t.AppendLine("ok    " + nom + " : " + f()); }
                catch (Exception e) { ok = false; t.AppendLine("ÉCHEC " + nom + " : " + e); }
            };
            var fort = new Profil { Gamma = 1.5, Ombres = 30, Couleurs = 120 };
            essai("écrans", () => string.Join(" ; ", Natif.Ecrans().Select(e => e.Gdi + " « " + e.Nom + " » HDR possible=" + e.HdrPossible + " actif=" + e.HdrActif)));
            essai("rampe gamma", () => string.Join(" ; ", Screen.AllScreens.Select(e =>
            {
                var o = Natif.LireRampe(e.DeviceName); var b = Courbe.Plausible(o) ? o : Courbe.Identite();
                bool mis = Natif.EcrireRampe(e.DeviceName, Courbe.Rampe(b, fort));
                var lu = Natif.LireRampe(e.DeviceName); Natif.EcrireRampe(e.DeviceName, b);
                return e.DeviceName + " lue=" + (o != null) + " acceptée=" + mis + " milieu relu=" + (lu == null ? "?" : lu[128].ToString());
            })));
            essai("filtre", () => { bool r = Natif.Filtre(Courbe.Matrice(fort, true)); Natif.FinFiltre(); return "accepté=" + r; });
            essai("moteur", () =>
            {
                var m = new Moteur(); m.Config.General = fort;
                for (int i = 0; i < 4; i++) { m.Tour(); Thread.Sleep(100); }
                var r = "image=" + (m.ImageActive != null) + " limite=" + m.Limite + " filtre=" + m.FiltreUtilise + " erreur=" + m.Erreur;
                bool note = File.Exists(Path.Combine(Moteur.Dossier, "a-restaurer.json"));
                m.Enregistrer(); m.ToutRemettre();
                if (m.ImageActive == null) throw new Exception("aucun réglage appliqué");
                if (File.Exists(Path.Combine(Moteur.Dossier, "a-restaurer.json"))) throw new Exception("remise en état incomplète");
                if (Json.Lire<Config>(Path.Combine(Moteur.Dossier, "reglages.json"))?.General.Gamma != 1.5) throw new Exception("réglages mal enregistrés");
                return r + " sauvegarde écrite=" + note;
            });
            essai("fenêtre", () =>
            {
                var m = new Moteur();
                try
                {
                    using (var f = new Fenetre(m, m.Config, false))
                    {
                        f.Show();
                        for (int i = 0; i < 15; i++) { Application.DoEvents(); Thread.Sleep(100); }
                        return f.Size.ToString();
                    }
                }
                finally { m.ToutRemettre(); }
            });
            File.WriteAllText(fichier, t.ToString(), new UTF8Encoding(false));
            return ok ? 0 : 1;
        }

        /// <summary>Captures d'écran du README, avec des données d'exemple.</summary>
        static void Capturer(string dossier)
        {
            Directory.CreateDirectory(dossier);
            var c = new Config { General = new Profil { Nom = "Réglage général", Gamma = 1.5, Ombres = 30, Couleurs = 110, CouperHdr = true } };
            c.Jeux.Add(new Profil { Nom = "Jeu d'horreur", Exe = "horreur.exe", Gamma = 1.9, Ombres = 50, Couleurs = 120, CouperHdr = true });
            c.Jeux.Add(new Profil { Nom = "Jeu de course", Exe = "course.exe", Gamma = 1.2, Ombres = 15, Couleurs = 105 });
            using (var f = new Fenetre(null, c, false, true))
            {
                f.Actualiser(new List<Ecran> { new Ecran { Nom = "Mon écran", HdrPossible = true } });
                f.Show(); Application.DoEvents();
                Photo(f, new Size(Theme.S(940), Theme.S(640)), Path.Combine(dossier, "fenetre.png"));
            }
            using (var b = new Bulle())
            {
                b.Preparer("Gamma 1.6", "Jeu d'horreur"); b.Show(); Application.DoEvents();
                Photo(b, b.Size, Path.Combine(dossier, "message-en-jeu.png"));
            }
        }

        /// <summary>Dessine le contenu, sans la bordure : Windows rogne les fenêtres plus grandes que l'écran.</summary>
        static void Photo(Form f, Size taille, string chemin)
        {
            using (var i = new Bitmap(taille.Width, taille.Height))
            {
                using (var g = Graphics.FromImage(i))
                {
                    g.Clear(f.BackColor);
                    if (f.Controls.Count == 0) f.DrawToBitmap(i, new Rectangle(Point.Empty, taille));
                    Enfants(g, f, Point.Empty);
                }
                i.Save(chemin);
            }
        }

        static void Enfants(Graphics g, Control parent, Point o)
        {
            foreach (Control c in parent.Controls)
            {
                if (!c.Visible) continue;
                var p = new Point(o.X + c.Left, o.Y + c.Top);
                using (var i = new Bitmap(c.Width, c.Height)) { c.DrawToBitmap(i, new Rectangle(Point.Empty, c.Size)); g.DrawImageUnscaled(i, p); }
                Enfants(g, c, p);
            }
        }
    }
}
