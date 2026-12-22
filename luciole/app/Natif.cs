// Appels à Windows : rampe gamma, HDR, filtre de couleurs plein écran, fenêtre au premier plan.
using System;
using System.Collections.Generic;
using System.Runtime.InteropServices;
using System.Text;

namespace Luciole
{
    public class Ecran
    {
        public string Gdi = "";      // \\.\DISPLAY1
        public string Nom = "";      // nom du moniteur
        public string Cle = "";      // identifiant stable du moniteur
        public bool HdrPossible, HdrActif;
        internal long Carte; internal uint Cible;
    }

    static class Natif
    {
        [DllImport("gdi32.dll", CharSet = CharSet.Unicode)] static extern IntPtr CreateDC(string pilote, string ecran, string port, IntPtr mode);
        [DllImport("gdi32.dll")] static extern bool DeleteDC(IntPtr dc);
        [DllImport("gdi32.dll")] static extern bool SetDeviceGammaRamp(IntPtr dc, [In] ushort[] rampe);
        [DllImport("gdi32.dll")] static extern bool GetDeviceGammaRamp(IntPtr dc, [Out] ushort[] rampe);

        [DllImport("user32.dll")] static extern int GetDisplayConfigBufferSizes(uint flags, out uint chemins, out uint modes);
        [DllImport("user32.dll")] static extern int QueryDisplayConfig(uint flags, ref uint nChemins, [Out] byte[] chemins, ref uint nModes, [Out] byte[] modes, IntPtr topo);
        [DllImport("user32.dll")] static extern int DisplayConfigGetDeviceInfo([In, Out] byte[] paquet);
        [DllImport("user32.dll")] static extern int DisplayConfigSetDeviceInfo([In] byte[] paquet);

        [DllImport("magnification.dll")] static extern bool MagInitialize();
        [DllImport("magnification.dll")] static extern bool MagUninitialize();
        [DllImport("magnification.dll")] static extern bool MagSetFullscreenColorEffect([In] float[] effet);

        [DllImport("user32.dll")] public static extern IntPtr GetForegroundWindow();
        [DllImport("user32.dll")] static extern uint GetWindowThreadProcessId(IntPtr h, out uint pid);
        [DllImport("kernel32.dll")] static extern IntPtr OpenProcess(uint acces, bool herite, uint pid);
        [DllImport("kernel32.dll")] static extern bool CloseHandle(IntPtr h);
        [DllImport("kernel32.dll", CharSet = CharSet.Unicode)] static extern bool QueryFullProcessImageName(IntPtr h, uint flags, StringBuilder nom, ref uint taille);

        [DllImport("user32.dll", SetLastError = true)] public static extern bool RegisterHotKey(IntPtr h, int id, uint mod, uint touche);
        [DllImport("user32.dll")] public static extern bool UnregisterHotKey(IntPtr h, int id);
        [DllImport("user32.dll", CharSet = CharSet.Unicode)] public static extern uint RegisterWindowMessage(string nom);
        [DllImport("user32.dll")] public static extern bool PostMessage(IntPtr h, uint msg, IntPtr w, IntPtr l);
        [DllImport("user32.dll")] public static extern bool SetForegroundWindow(IntPtr h);
        [DllImport("dwmapi.dll")] static extern int DwmSetWindowAttribute(IntPtr h, int attr, ref int val, int taille);

        // ---- Rampe gamma ----

        static T AvecDc<T>(string gdi, Func<IntPtr, T> f)
        {
            var dc = CreateDC("DISPLAY", gdi, null, IntPtr.Zero);
            if (dc == IntPtr.Zero) return default(T);
            try { return f(dc); } finally { DeleteDC(dc); }
        }

        public static ushort[] LireRampe(string gdi) => AvecDc(gdi, dc =>
        { var r = new ushort[768]; return GetDeviceGammaRamp(dc, r) ? r : null; });

        public static bool EcrireRampe(string gdi, ushort[] r) => AvecDc(gdi, dc => SetDeviceGammaRamp(dc, r));

        // ---- Écrans et HDR (API DisplayConfig, paquets d'octets : en-tête type, taille, carte, id) ----

        static byte[] Paquet(int type, int taille, long carte, uint id)
        {
            var b = new byte[taille];
            BitConverter.GetBytes(type).CopyTo(b, 0); BitConverter.GetBytes(taille).CopyTo(b, 4);
            BitConverter.GetBytes(carte).CopyTo(b, 8); BitConverter.GetBytes(id).CopyTo(b, 16);
            return b;
        }

        static string Texte(byte[] b, int debut, int octets)
        {
            var s = Encoding.Unicode.GetString(b, debut, octets); int z = s.IndexOf('\0');
            return z < 0 ? s : s.Substring(0, z);
        }

        public static List<Ecran> Ecrans()
        {
            const uint ACTIFS = 2; const int CHEMIN = 72, MODE = 64;
            var liste = new List<Ecran>();
            byte[] chemins = null; uint nc = 0, nm = 0;
            int code = 122;
            for (int essai = 0; essai < 3 && code == 122; essai++)   // 122 : un écran vient d'être branché
            {
                if (GetDisplayConfigBufferSizes(ACTIFS, out nc, out nm) != 0) return liste;
                chemins = new byte[nc * CHEMIN];
                code = QueryDisplayConfig(ACTIFS, ref nc, chemins, ref nm, new byte[nm * MODE], IntPtr.Zero);
            }
            if (code != 0) return liste;
            for (int i = 0; i < nc; i++)
            {
                int d = i * CHEMIN;
                var e = new Ecran { Carte = BitConverter.ToInt64(chemins, d + 20), Cible = BitConverter.ToUInt32(chemins, d + 28) };
                var source = Paquet(1, 84, BitConverter.ToInt64(chemins, d), BitConverter.ToUInt32(chemins, d + 8));
                if (DisplayConfigGetDeviceInfo(source) == 0) e.Gdi = Texte(source, 20, 64);
                var cible = Paquet(2, 420, e.Carte, e.Cible);
                if (DisplayConfigGetDeviceInfo(cible) == 0) { e.Nom = Texte(cible, 36, 128); e.Cle = Texte(cible, 164, 256); }
                if (e.Nom == "") e.Nom = "Écran " + (i + 1);
                if (e.Cle == "") e.Cle = e.Gdi;
                LireHdr(e);
                liste.Add(e);
            }
            return liste;
        }

        static void LireHdr(Ecran e)
        {
            // Windows 11 24H2 distingue le HDR de la « gestion automatique des couleurs ».
            var b = Paquet(15, 36, e.Carte, e.Cible);
            if (DisplayConfigGetDeviceInfo(b) == 0)
            {
                e.HdrPossible = (b[20] & 0x10) != 0;
                e.HdrActif = BitConverter.ToInt32(b, 32) == 2;
                return;
            }
            b = Paquet(9, 32, e.Carte, e.Cible);
            if (DisplayConfigGetDeviceInfo(b) != 0) return;
            e.HdrPossible = (b[20] & 1) != 0;
            e.HdrActif = (b[20] & 2) != 0 && (b[20] & 4) == 0;
        }

        public static bool MettreHdr(Ecran e, bool actif)
        {
            foreach (var type in new[] { 16, 10 })   // 16 : Windows 11 24H2 ; 10 : versions d'avant
            {
                var b = Paquet(type, 24, e.Carte, e.Cible);
                b[20] = (byte)(actif ? 1 : 0);
                if (DisplayConfigSetDeviceInfo(b) == 0) return true;
            }
            return false;
        }

        // ---- Filtre de couleurs plein écran ----

        static bool filtrePret;

        public static bool Filtre(float[] matrice)
        {
            if (!filtrePret && !(filtrePret = MagInitialize())) return false;
            return MagSetFullscreenColorEffect(matrice);
        }

        public static void FinFiltre()
        {
            if (!filtrePret) return;
            MagSetFullscreenColorEffect(new float[] { 1,0,0,0,0, 0,1,0,0,0, 0,0,1,0,0, 0,0,0,1,0, 0,0,0,0,1 });
            MagUninitialize(); filtrePret = false;
        }

        // ---- Fenêtres ----

        /// <summary>Nom du fichier exe d'une fenêtre. Ne lit que le nom : rien n'est ouvert dans le jeu.</summary>
        public static string ExeDe(IntPtr fenetre, out uint pid)
        {
            pid = 0;
            if (fenetre == IntPtr.Zero) return "";
            GetWindowThreadProcessId(fenetre, out pid);
            var h = OpenProcess(0x1000 /* PROCESS_QUERY_LIMITED_INFORMATION */, false, pid);
            if (h == IntPtr.Zero) return "";
            try
            {
                var s = new StringBuilder(1024); uint n = 1024;
                return QueryFullProcessImageName(h, 0, s, ref n) ? System.IO.Path.GetFileName(s.ToString()) : "";
            }
            finally { CloseHandle(h); }
        }

        public static void BarreSombre(IntPtr h)
        {
            int un = 1;
            try { if (DwmSetWindowAttribute(h, 20, ref un, 4) != 0) DwmSetWindowAttribute(h, 19, ref un, 4); }
            catch (Exception) { }   // purement décoratif
        }
    }
}
