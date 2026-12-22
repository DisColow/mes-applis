// Petits contrôles dessinés à la main, thème sombre.
using System;
using System.Collections.Generic;
using System.Drawing;
using System.Drawing.Drawing2D;
using System.Windows.Forms;

namespace Luciole
{
    static class Theme
    {
        public static readonly Color Fond = Color.FromArgb(18, 20, 28), Carte = Color.FromArgb(28, 31, 43),
            Bord = Color.FromArgb(44, 49, 66), Creux = Color.FromArgb(50, 55, 74), Texte = Color.FromArgb(236, 238, 245),
            Doux = Color.FromArgb(160, 167, 188), Jaune = Color.FromArgb(255, 211, 92), Alerte = Color.FromArgb(255, 150, 110);

        public static float Echelle = 1;
        public static int S(double v) => (int)Math.Round(v * Echelle);

        // Tailles en pixels : tout suit la même échelle que la mise en page.
        public static Font Police(float px, bool gras = false) =>
            new Font("Segoe UI", px * Echelle, gras ? FontStyle.Bold : FontStyle.Regular, GraphicsUnit.Pixel);

        public static GraphicsPath Arrondi(RectangleF r, float rayon)
        {
            var p = new GraphicsPath(); float d = Math.Max(1, Math.Min(rayon * 2, Math.Min(r.Width, r.Height)));
            p.AddArc(r.X, r.Y, d, d, 180, 90); p.AddArc(r.Right - d, r.Y, d, d, 270, 90);
            p.AddArc(r.Right - d, r.Bottom - d, d, d, 0, 90); p.AddArc(r.X, r.Bottom - d, d, d, 90, 90);
            p.CloseFigure(); return p;
        }

        public static void Remplir(Graphics g, RectangleF r, float rayon, Color c)
        {
            using (var p = Arrondi(r, rayon)) using (var b = new SolidBrush(c)) g.FillPath(b, p);
        }

        public static void Contour(Graphics g, RectangleF r, float rayon, Color c, float e = 1)
        {
            using (var p = Arrondi(r, rayon)) using (var s = new Pen(c, e)) g.DrawPath(s, p);
        }
    }

    abstract class Dessine : Control
    {
        protected bool Survol;

        protected Dessine()
        {
            SetStyle(ControlStyles.AllPaintingInWmPaint | ControlStyles.OptimizedDoubleBuffer | ControlStyles.UserPaint
                | ControlStyles.ResizeRedraw | ControlStyles.SupportsTransparentBackColor | ControlStyles.Selectable, true);
            BackColor = Theme.Carte; ForeColor = Theme.Texte; TabStop = true;
        }

        protected override void OnMouseEnter(EventArgs e) { Survol = true; Invalidate(); base.OnMouseEnter(e); }
        protected override void OnMouseLeave(EventArgs e) { Survol = false; Invalidate(); base.OnMouseLeave(e); }
        protected override void OnGotFocus(EventArgs e) { Invalidate(); base.OnGotFocus(e); }
        protected override void OnLostFocus(EventArgs e) { Invalidate(); base.OnLostFocus(e); }
        protected override void OnTextChanged(EventArgs e) { Invalidate(); base.OnTextChanged(e); }
        protected override void OnEnabledChanged(EventArgs e) { Invalidate(); base.OnEnabledChanged(e); }

        protected override void OnPaint(PaintEventArgs e)
        {
            e.Graphics.SmoothingMode = SmoothingMode.AntiAlias;
            e.Graphics.TextRenderingHint = System.Drawing.Text.TextRenderingHint.AntiAliasGridFit;
            Peindre(e.Graphics);
        }

        protected abstract void Peindre(Graphics g);

        protected void Ecrire(Graphics g, string t, Font f, Color c, RectangleF r,
            StringAlignment h = StringAlignment.Near, StringAlignment v = StringAlignment.Center, bool lignes = false)
        {
            using (var b = new SolidBrush(c))
            using (var sf = new StringFormat { Alignment = h, LineAlignment = v, Trimming = StringTrimming.EllipsisCharacter })
            {
                if (!lignes) sf.FormatFlags |= StringFormatFlags.NoWrap;
                g.DrawString(t, f, b, r, sf);
            }
        }
    }

    /// <summary>Texte simple, sur une ou plusieurs lignes.</summary>
    class Texte : Dessine
    {
        public StringAlignment Vertical = StringAlignment.Near;
        public Texte(string t, float taille = 13, bool gras = false, Color? couleur = null)
        { Text = t; Font = Theme.Police(taille, gras); ForeColor = couleur ?? Theme.Texte; TabStop = false; SetStyle(ControlStyles.Selectable, false); }
        protected override void Peindre(Graphics g) => Ecrire(g, Text, Font, ForeColor, ClientRectangle, v: Vertical, lignes: true);
    }

    /// <summary>Panneau arrondi.</summary>
    class Carte : Panel
    {
        public Carte() { DoubleBuffered = true; BackColor = Theme.Carte; }
        protected override void OnPaint(PaintEventArgs e)
        {
            e.Graphics.Clear(Theme.Fond);
            e.Graphics.SmoothingMode = SmoothingMode.AntiAlias;
            var r = new RectangleF(0.5f, 0.5f, Width - 1.5f, Height - 1.5f);
            Theme.Remplir(e.Graphics, r, Theme.S(14), Theme.Carte);
            Theme.Contour(e.Graphics, r, Theme.S(14), Theme.Bord);
        }
    }

    class Bouton : Dessine
    {
        public bool Principal, Choisi;
        public Bouton(string t) { Text = t; Font = Theme.Police(13); Cursor = Cursors.Hand; AccessibleRole = AccessibleRole.PushButton; }

        protected override void Peindre(Graphics g)
        {
            var r = new RectangleF(1, 1, Width - 3, Height - 3); bool plein = Principal || Choisi;
            Theme.Remplir(g, r, Theme.S(8), !Enabled ? Theme.Bord : plein ? Theme.Jaune : Survol ? Theme.Creux : Theme.Bord);
            if (Focused) Theme.Contour(g, r, Theme.S(8), Theme.Texte, 1.5f);
            Ecrire(g, Text, Font, !Enabled ? Theme.Doux : plein ? Theme.Fond : Theme.Texte, r, StringAlignment.Center);
        }

        protected override void OnKeyDown(KeyEventArgs e)
        { if (e.KeyCode == Keys.Space || e.KeyCode == Keys.Enter) { e.Handled = true; OnClick(EventArgs.Empty); } base.OnKeyDown(e); }
        protected override void OnMouseDown(MouseEventArgs e) { Focus(); base.OnMouseDown(e); }
    }

    class Interrupteur : Dessine
    {
        bool actif;
        public event Action Bascule;
        public bool Actif { get { return actif; } set { if (actif != value) { actif = value; Invalidate(); } } }
        public Interrupteur(string nom) { AccessibleName = nom; AccessibleRole = AccessibleRole.CheckButton; Cursor = Cursors.Hand; Size = new Size(Theme.S(50), Theme.S(28)); }

        protected override void Peindre(Graphics g)
        {
            var r = new RectangleF(1.5f, 1.5f, Width - 4, Height - 4);
            Theme.Remplir(g, r, r.Height / 2, actif ? Theme.Jaune : Theme.Creux);
            if (Focused) Theme.Contour(g, r, r.Height / 2, Theme.Texte, 1.5f);
            float d = r.Height - Theme.S(6), y = r.Y + Theme.S(3);
            using (var b = new SolidBrush(actif ? Theme.Fond : Theme.Doux))
                g.FillEllipse(b, actif ? r.Right - d - Theme.S(3) : r.X + Theme.S(3), y, d, d);
        }

        void Basculer() { Actif = !Actif; Bascule?.Invoke(); }
        protected override void OnClick(EventArgs e) { Focus(); Basculer(); base.OnClick(e); }
        protected override void OnKeyDown(KeyEventArgs e)
        { if (e.KeyCode == Keys.Space || e.KeyCode == Keys.Enter) { e.Handled = true; Basculer(); } base.OnKeyDown(e); }
    }

    class Curseur : Dessine
    {
        readonly int min, max, pas; readonly Func<int, string> format; readonly string aide;
        int valeur;
        public event Action Change;
        public int Valeur { get { return valeur; } set { valeur = Math.Max(min, Math.Min(max, value)); Invalidate(); } }

        public Curseur(string nom, string aide, int min, int max, int pas, Func<int, string> format)
        {
            Text = nom; this.aide = aide; this.min = min; this.max = max; this.pas = pas; this.format = format;
            AccessibleName = nom; AccessibleRole = AccessibleRole.Slider; Height = Theme.S(58); Cursor = Cursors.Hand;
        }

        float X0 => Theme.S(9);
        float Largeur => Width - Theme.S(18);
        float Y => Theme.S(42);

        protected override void Peindre(Graphics g)
        {
            using (var f = Theme.Police(14, true)) using (var p = Theme.Police(12))
            {
                Ecrire(g, Text, f, Theme.Texte, new RectangleF(0, 0, Theme.S(90), Theme.S(24)));
                Ecrire(g, aide, p, Theme.Doux, new RectangleF(Theme.S(90), 0, Width - Theme.S(160), Theme.S(25)));
                Ecrire(g, format(valeur), f, Theme.Jaune, new RectangleF(Width - Theme.S(70), 0, Theme.S(70), Theme.S(24)), StringAlignment.Far);
            }
            float t = (valeur - min) / (float)(max - min), x = X0 + t * Largeur, e = Theme.S(6), r = Theme.S(Focused || Survol ? 9 : 8);
            Theme.Remplir(g, new RectangleF(X0, Y - e / 2, Largeur, e), e / 2, Theme.Creux);
            if (t > 0.01f) Theme.Remplir(g, new RectangleF(X0, Y - e / 2, x - X0, e), e / 2, Theme.Jaune);
            using (var b = new SolidBrush(Theme.Texte)) g.FillEllipse(b, x - r, Y - r, r * 2, r * 2);
        }

        void Regler(int v) { var a = valeur; Valeur = v; if (a != valeur) Change?.Invoke(); }
        void Souris(int x) => Regler(min + (int)Math.Round((x - X0) / Largeur * (max - min) / pas) * pas);
        protected override void OnMouseDown(MouseEventArgs e) { Focus(); if (e.Button == MouseButtons.Left && e.Y > Theme.S(26)) { Capture = true; Souris(e.X); } base.OnMouseDown(e); }
        protected override void OnMouseMove(MouseEventArgs e) { if (e.Button == MouseButtons.Left && Capture && e.Y > -Theme.S(200) && Focused) Souris(e.X); base.OnMouseMove(e); }
        protected override void OnMouseWheel(MouseEventArgs e) { Regler(valeur + Math.Sign(e.Delta) * pas); base.OnMouseWheel(e); }
        protected override bool IsInputKey(Keys k) => k == Keys.Left || k == Keys.Right || k == Keys.Up || k == Keys.Down || base.IsInputKey(k);
        protected override void OnKeyDown(KeyEventArgs e)
        {
            if (e.KeyCode == Keys.Left || e.KeyCode == Keys.Down) Regler(valeur - pas);
            if (e.KeyCode == Keys.Right || e.KeyCode == Keys.Up) Regler(valeur + pas);
            base.OnKeyDown(e);
        }
    }

    /// <summary>Carrés presque noirs : sur un écran bien réglé, on les distingue tous.</summary>
    class Mire : Dessine
    {
        static readonly int[] Niveaux = { 4, 8, 12, 18, 26, 36, 50, 70 };
        public Mire() { TabStop = false; SetStyle(ControlStyles.Selectable, false); AccessibleName = "Mire de carrés sombres"; }
        protected override void Peindre(Graphics g)
        {
            Theme.Remplir(g, new RectangleF(0, 0, Width - 1, Height - 1), Theme.S(8), Color.Black);
            float c = Height - Theme.S(20), ecart = (Width - c * Niveaux.Length) / (Niveaux.Length + 1);
            for (int i = 0; i < Niveaux.Length; i++)
                using (var b = new SolidBrush(Color.FromArgb(Niveaux[i], Niveaux[i], Niveaux[i])))
                    g.FillRectangle(b, ecart + i * (c + ecart), Theme.S(10), c, c);
        }
    }

    /// <summary>Liste : réglage général puis les jeux.</summary>
    class ListeProfils : Dessine
    {
        public List<Profil> Profils = new List<Profil>();
        public Profil Choisi, Actif;
        public event Action<Profil> Choix;
        int haut;   // défilement, en lignes
        int H => Theme.S(38);
        int Visibles => Math.Max(1, Height / H);

        public ListeProfils() { AccessibleRole = AccessibleRole.List; AccessibleName = "Réglages par jeu"; Cursor = Cursors.Hand; }

        protected override void Peindre(Graphics g)
        {
            haut = Math.Max(0, Math.Min(haut, Profils.Count - Visibles));
            using (var f = Theme.Police(13)) using (var fg = Theme.Police(13, true)) using (var petit = Theme.Police(11.5f))
                for (int i = haut; i < Profils.Count && i < haut + Visibles; i++)
                {
                    var p = Profils[i]; var r = new RectangleF(1, (i - haut) * H + 1, Width - 3, H - Theme.S(4));
                    bool ici = p == Choisi;
                    if (ici) { Theme.Remplir(g, r, Theme.S(8), Theme.Creux); if (Focused) Theme.Contour(g, r, Theme.S(8), Theme.Jaune); }
                    if (p == Actif) using (var b = new SolidBrush(Theme.Jaune)) g.FillEllipse(b, Theme.S(10), r.Y + r.Height / 2 - Theme.S(4), Theme.S(8), Theme.S(8));
                    Ecrire(g, p.Nom, ici ? fg : f, Theme.Texte, new RectangleF(Theme.S(24), r.Y, Width - Theme.S(130), r.Height));
                    Ecrire(g, "γ " + p.Gamma.ToString("0.0") + (p.CouperHdr ? " · sans HDR" : ""), petit, Theme.Doux,
                        new RectangleF(Width - Theme.S(112), r.Y, Theme.S(102), r.Height), StringAlignment.Far);
                }
            if (Profils.Count > Visibles)
            {
                float t = Height * Visibles / (float)Profils.Count;
                Theme.Remplir(g, new RectangleF(Width - Theme.S(4), haut * Height / (float)Profils.Count, Theme.S(3), t), Theme.S(1.5), Theme.Doux);
            }
        }

        public void Montrer(Profil p)
        {
            Choisi = p; int i = Profils.IndexOf(p);
            if (i >= 0) { if (i < haut) haut = i; if (i >= haut + Visibles) haut = i - Visibles + 1; }
            Invalidate();
        }

        void Prendre(int i) { if (i >= 0 && i < Profils.Count) { Montrer(Profils[i]); Choix?.Invoke(Choisi); } }
        protected override void OnMouseDown(MouseEventArgs e) { Focus(); if (e.Y / H < Visibles) Prendre(haut + e.Y / H); base.OnMouseDown(e); }
        protected override void OnMouseWheel(MouseEventArgs e) { haut -= Math.Sign(e.Delta); Invalidate(); base.OnMouseWheel(e); }
        protected override bool IsInputKey(Keys k) => k == Keys.Up || k == Keys.Down || base.IsInputKey(k);
        protected override void OnKeyDown(KeyEventArgs e)
        {
            if (e.KeyCode == Keys.Up) Prendre(Profils.IndexOf(Choisi) - 1);
            if (e.KeyCode == Keys.Down) Prendre(Profils.IndexOf(Choisi) + 1);
            base.OnKeyDown(e);
        }
    }

    /// <summary>Petit message par-dessus le jeu, qui ne prend ni le clavier ni la souris.</summary>
    class Bulle : Form
    {
        readonly Timer fin = new Timer { Interval = 1600 };
        string titre = "", detail = "";

        public Bulle()
        {
            FormBorderStyle = FormBorderStyle.None; ShowInTaskbar = false; StartPosition = FormStartPosition.Manual;
            BackColor = Theme.Carte; Size = new Size(Theme.S(340), Theme.S(76)); Opacity = 0.93; DoubleBuffered = true;
            fin.Tick += (s, e) => { fin.Stop(); Hide(); };
        }

        protected override bool ShowWithoutActivation => true;
        protected override CreateParams CreateParams
        {
            get
            {
                var p = base.CreateParams;
                p.ExStyle |= 0x8 | 0x20 | 0x80 | 0x80000 | 0x08000000;   // devant, traversée par les clics, hors alt-tab, jamais active
                return p;
            }
        }

        public void Preparer(string t, string d)
        {
            titre = t; detail = d;
            using (var c = Theme.Arrondi(new RectangleF(0, 0, Width, Height), Theme.S(14))) Region = new Region(c);
            Invalidate();
        }

        public void Dire(string t, string d, Screen ecran)
        {
            Preparer(t, d);
            Location = new Point(ecran.Bounds.X + (ecran.Bounds.Width - Width) / 2, ecran.Bounds.Y + Theme.S(60));
            fin.Stop(); fin.Start();
            if (!Visible) Show();
        }

        protected override void OnPaint(PaintEventArgs e)
        {
            var g = e.Graphics; g.SmoothingMode = SmoothingMode.AntiAlias;
            g.TextRenderingHint = System.Drawing.Text.TextRenderingHint.AntiAliasGridFit;
            using (var j = new SolidBrush(Theme.Jaune)) using (var c = new SolidBrush(Theme.Creux))
            {
                int d = Theme.S(34); var r = new Rectangle(Theme.S(20), (Height - d) / 2, d, d);
                g.FillEllipse(c, r); g.FillPie(j, r, -90, 180);
            }
            using (var f = Theme.Police(18, true)) using (var p = Theme.Police(12.5f))
            using (var b = new SolidBrush(Theme.Texte)) using (var q = new SolidBrush(Theme.Doux))
            using (var sf = new StringFormat(StringFormatFlags.NoWrap) { Trimming = StringTrimming.EllipsisCharacter })
            {
                g.DrawString(titre, f, b, new RectangleF(Theme.S(68), Theme.S(13), Width - Theme.S(80), Theme.S(28)), sf);
                g.DrawString(detail, p, q, new RectangleF(Theme.S(69), Theme.S(41), Width - Theme.S(80), Theme.S(22)), sf);
            }
        }
    }
}
