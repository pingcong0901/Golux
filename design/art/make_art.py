#!/usr/bin/env python3
"""Generates the self-made Golux illustrations as SVG (no third-party artwork).

    python3 design/art/make_art.py      # writes design/art/svg/*.svg
    node design/art/render.mjs          # renders PNG/JPEG into the Android and iOS projects

All shapes are drawn here by hand; the output is original work owned by the project.
"""
import math
import os
import random

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "svg")
W = H = 400
GOLD = "#B8935A"


def svg(body, defs="", size=W):
    return (f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {size} {size}" width="{size}" height="{size}">'
            f"<defs>{defs}</defs>{body}</svg>")


def lin(id_, c1, c2, x2=0, y2=1):
    return (f'<linearGradient id="{id_}" x1="0" y1="0" x2="{x2}" y2="{y2}">'
            f'<stop offset="0" stop-color="{c1}"/><stop offset="1" stop-color="{c2}"/></linearGradient>')


def rect(x, y, w, h, fill, extra=""):
    return f'<rect x="{x:.1f}" y="{y:.1f}" width="{w:.1f}" height="{h:.1f}" fill="{fill}" {extra}/>'


def poly(points, fill, extra=""):
    pts = " ".join(f"{x:.1f},{y:.1f}" for x, y in points)
    return f'<polygon points="{pts}" fill="{fill}" {extra}/>'


def path(d, fill, extra=""):
    return f'<path d="{d}" fill="{fill}" {extra}/>'


def hills(y0, amp, freq, phase, fill, seed=0):
    """Smooth rolling ridge from left to right, closed to the bottom."""
    pts = []
    for i in range(0, 41):
        x = i * W / 40
        y = y0 + amp * math.sin(i * freq + phase) + amp * 0.4 * math.sin(i * freq * 2.3 + phase * 1.7 + seed)
        pts.append((x, y))
    d = f"M0,{H} L" + " L".join(f"{x:.1f},{y:.1f}" for x, y in pts) + f" L{W},{H} Z"
    return path(d, fill)


def stars(n, ymax, seed):
    r = random.Random(seed)
    return "".join(
        f'<circle cx="{r.uniform(0, W):.1f}" cy="{r.uniform(0, ymax):.1f}" r="{r.uniform(0.6, 1.6):.1f}" fill="#fff" opacity="{r.uniform(0.3, 0.9):.2f}"/>'
        for _ in range(n))


# --- 1. Petronas Twin Towers (dusk) ---------------------------------------------------------
def petronas():
    defs = lin("sky", "#0E1A33", "#5B7DB1") + lin("tw", "#C9D3E6", "#7E8CA8", 1, 0) + lin("glow", "#F3D9A4", "#B8935A")
    b = rect(0, 0, W, H, "url(#sky)") + stars(60, 200, 1)
    b += f'<circle cx="320" cy="78" r="22" fill="#F6E7C1" opacity="0.9"/>'

    def tower(cx):
        s = ""
        tiers = [(300, 54), (250, 50), (205, 44), (165, 36), (132, 28), (104, 20), (84, 12)]
        prev = 400
        for y, w in tiers:
            s += rect(cx - w / 2, y, w, prev - y, "url(#tw)")
            prev = y
        s += poly([(cx - 4, 84), (cx + 4, 84), (cx + 1, 20), (cx - 1, 20)], "#DDE3EF")
        r = random.Random(cx)
        for y in range(110, 395, 9):
            w = next(w for ty, w in tiers if y >= ty)
            for x in range(int(cx - w / 2 + 4), int(cx + w / 2 - 4), 6):
                if r.random() < 0.55:
                    s += rect(x, y, 3, 4, "url(#glow)", 'opacity="0.85"')
        return s

    b += tower(150) + tower(250)
    b += rect(150, 205, 100, 8, "#AEB9CF") + poly([(170, 213), (200, 240), (230, 213)], "none", 'stroke="#AEB9CF" stroke-width="3"')
    r = random.Random(7)
    x = 0
    city = ""
    while x < W:
        w = r.uniform(18, 40)
        h = r.uniform(30, 90)
        if not (95 < x < 290):
            city += rect(x, H - h, w, h, "#16233F")
        x += w + 2
    b += city + rect(0, 380, W, 20, "#0E1A33")
    return svg(b, defs)


# --- 2. Batu Caves --------------------------------------------------------------------------
def batu():
    defs = lin("sky", "#F4D38A", "#E9A65A") + lin("rock", "#5D6B52", "#2E3B2C")
    b = rect(0, 0, W, H, "url(#sky)")
    b += path("M0,170 C60,120 120,90 200,95 C280,90 340,120 400,160 L400,400 L0,400 Z", "url(#rock)")
    b += path("M150,150 C170,120 230,120 250,150 L250,175 L150,175 Z", "#1A2219")
    colors = ["#E94B4B", "#F28C38", "#F6C343", "#5CC16B", "#3BA7D9", "#6C6BD9", "#C55BC7"]
    steps = 22
    for i in range(steps):
        y = 380 - i * 9.5
        w = 120 - i * 2.2
        c = colors[i % len(colors)]
        b += rect(200 - w / 2, y, w, 9.5, c)
        b += rect(200 - w / 2, y, w, 2, "#ffffff", 'opacity="0.25"')
    # golden statue (abstract standing figure with spear)
    b += path("M70,400 L80,250 C80,232 104,232 104,250 L114,400 Z", GOLD)
    b += f'<circle cx="92" cy="232" r="14" fill="{GOLD}"/>'
    b += path("M88,212 L96,212 L92,196 Z", "#E7C98C")
    b += rect(122, 180, 4, 220, "#D7B677") + poly([(118, 182), (130, 182), (124, 160)], "#E7C98C")
    b += path("M300,400 C300,320 330,300 360,300 C390,300 400,320 400,330 L400,400 Z", "#3F5A3A")
    b += path("M290,320 q20,-40 40,0 q20,-40 40,0", "none", 'stroke="#2E7D5B" stroke-width="10" stroke-linecap="round"')
    return svg(b, defs)


# --- 3. Genting Highlands -------------------------------------------------------------------
def genting():
    defs = lin("sky", "#7FA3D6", "#E3ECF7")
    b = rect(0, 0, W, H, "url(#sky)")
    b += hills(170, 28, 0.35, 0.5, "#9FB4D6")
    b += hills(215, 30, 0.28, 2.0, "#6F8AB8")
    b += hills(275, 26, 0.32, 4.0, "#3A4E7A")
    b += hills(330, 18, 0.25, 1.0, "#22335A")
    # resort on the peak
    for i, (x, w, h) in enumerate([(250, 26, 70), (278, 20, 52), (300, 30, 84), (332, 18, 46)]):
        b += rect(x, 175 - h, w, h, "#F4F6FB")
        for yy in range(int(180 - h), 170, 8):
            b += rect(x + 4, yy, w - 8, 3, "#B5C7E3")
    # clouds
    for cx, cy, s in [(80, 110, 1.0), (180, 150, 0.8), (340, 210, 1.1), (120, 240, 0.9)]:
        b += f'<g opacity="0.9" fill="#fff"><ellipse cx="{cx}" cy="{cy}" rx="{38*s}" ry="{13*s}"/><ellipse cx="{cx-18*s}" cy="{cy-8*s}" rx="{18*s}" ry="{12*s}"/><ellipse cx="{cx+14*s}" cy="{cy-10*s}" rx="{20*s}" ry="{14*s}"/></g>'
    # cable car line
    b += '<path d="M0,330 Q200,250 400,120" fill="none" stroke="#1C2B4A" stroke-width="2"/>'
    for t in (0.3, 0.62):
        x = 400 * t
        y = (1 - t) ** 2 * 330 + 2 * (1 - t) * t * 250 + t ** 2 * 120
        b += f'<line x1="{x}" y1="{y}" x2="{x}" y2="{y+14}" stroke="#1C2B4A" stroke-width="2"/>'
        b += f'<rect x="{x-14}" y="{y+14}" width="28" height="22" rx="6" fill="{GOLD}"/>'
        b += f'<rect x="{x-10}" y="{y+18}" width="20" height="8" rx="2" fill="#F6E7C1"/>'
    return svg(b, defs)


# --- 4. George Town shophouses --------------------------------------------------------------
def georgetown():
    defs = lin("sky", "#F7D9A8", "#F0B67B")
    b = rect(0, 0, W, H, "url(#sky)")
    b += f'<circle cx="300" cy="90" r="34" fill="#FBE7C4"/>'
    facades = ["#E58B6B", "#6FB3A8", "#F2C46D", "#B5523B", "#8DB7D9"]
    x = -10
    i = 0
    while x < W:
        w = 92
        c = facades[i % len(facades)]
        top = 140 + (i % 2) * 12
        b += poly([(x - 4, top), (x + w / 2, top - 30), (x + w + 4, top)], "#9C3E2A")
        b += rect(x, top, w, 260, c)
        b += rect(x, top, w, 6, "#ffffff", 'opacity="0.35"')
        for wx in (x + 14, x + 52):
            b += rect(wx, top + 30, 26, 46, "#3B2A22", 'opacity="0.8"')
            b += rect(wx + 12, top + 30, 2, 46, c)
        b += rect(x, top + 100, w, 6, "#ffffff", 'opacity="0.5"')
        b += path(f"M{x+16},{top+260} L{x+16},{top+150} Q{x+46},{top+120} {x+76},{top+150} L{x+76},{top+260} Z", "#3B2A22", 'opacity="0.75"')
        x += w + 2
        i += 1
    b += rect(0, 360, W, 40, "#7A5A48")
    # bicycle mural hint
    b += '<g fill="none" stroke="#1C1C1C" stroke-width="3"><circle cx="150" cy="370" r="16"/><circle cx="210" cy="370" r="16"/><path d="M150,370 L172,346 L196,346 L210,370 M172,346 L180,370 L196,346"/></g>'
    return svg(b, defs)


# --- 5. Langkawi Sky Bridge -----------------------------------------------------------------
def skybridge():
    defs = lin("sky", "#7FD1C7", "#E8F6F2") + lin("sea", "#0F5C6E", "#1C8A96")
    b = rect(0, 0, W, H, "url(#sky)")
    b += rect(0, 250, W, 150, "url(#sea)")
    for y in range(262, 400, 14):
        b += f'<path d="M0,{y} q25,-4 50,0 t50,0 t50,0 t50,0 t50,0 t50,0 t50,0 t50,0" fill="none" stroke="#fff" stroke-width="1" opacity="0.25"/>'
    b += path("M-10,260 L60,170 L110,215 L170,120 L240,210 L300,160 L410,260 Z", "#2F6B4F")
    b += path("M-10,300 L40,230 L120,280 L200,190 L290,270 L340,220 L410,300 L410,400 L-10,400 Z", "#1F4D38")
    b += path("M60,330 Q200,250 340,330", "none", 'stroke="#F4F1EA" stroke-width="7" stroke-linecap="round"')
    b += path("M60,326 Q200,246 340,326", "none", f'stroke="{GOLD}" stroke-width="2" stroke-linecap="round"')
    b += rect(212, 150, 5, 145, "#E7E3DA")
    for x in (90, 130, 170, 250, 290, 320):
        yb = 330 - 80 * (1 - ((x - 200) / 140) ** 2)
        b += f'<line x1="214" y1="155" x2="{x}" y2="{yb:.1f}" stroke="#E7E3DA" stroke-width="1.2"/>'
    b += '<g fill="#fff" opacity="0.9"><ellipse cx="90" cy="80" rx="40" ry="12"/><ellipse cx="300" cy="60" rx="34" ry="10"/></g>'
    return svg(b, defs)


# --- 6. Melaka Red Square -------------------------------------------------------------------
def melaka():
    defs = lin("sky", "#F7C9A8", "#E58B6B") + lin("riv", "#5A8FA8", "#2F5F75")
    b = rect(0, 0, W, H, "url(#sky)")
    red = "#9E2F2A"
    b += rect(40, 180, 240, 150, red)
    b += poly([(30, 182), (160, 140), (290, 182)], "#7E2420")
    for x in range(56, 270, 34):
        b += rect(x, 205, 18, 30, "#F1E3D3") + rect(x, 255, 18, 30, "#F1E3D3")
    b += path("M130,330 L130,290 Q160,265 190,290 L190,330 Z", "#5A1A17")
    # clock tower
    b += rect(300, 150, 46, 180, red) + poly([(294, 152), (323, 110), (352, 152)], "#7E2420")
    b += f'<circle cx="323" cy="180" r="13" fill="#F1E3D3"/><path d="M323,180 L323,171 M323,180 L330,184" stroke="#5A1A17" stroke-width="2"/>'
    # palm
    b += path("M372,330 Q366,250 376,190", "none", 'stroke="#6B4A2B" stroke-width="7"')
    for a in range(0, 360, 50):
        ex = 376 + 40 * math.cos(math.radians(a))
        ey = 190 + 22 * math.sin(math.radians(a))
        b += f'<path d="M376,190 Q{(376+ex)/2:.1f},{min(ey,190)-18:.1f} {ex:.1f},{ey:.1f}" fill="none" stroke="#2F6B3A" stroke-width="6" stroke-linecap="round"/>'
    b += rect(0, 330, W, 70, "url(#riv)")
    for y in (345, 362, 380):
        b += f'<line x1="20" y1="{y}" x2="380" y2="{y}" stroke="#fff" stroke-width="1" opacity="0.25" stroke-dasharray="20 14"/>'
    b += path("M40,350 L120,350 L110,362 L50,362 Z", "#F1E3D3")
    return svg(b, defs)


# --- 7. Cameron Highlands tea terraces ------------------------------------------------------
def cameron():
    defs = lin("sky", "#CFE8C0", "#F3F8EE")
    b = rect(0, 0, W, H, "url(#sky)")
    b += hills(120, 16, 0.3, 1.0, "#A9D18E")
    greens = ["#8CC56E", "#6FAE55", "#5A9A46", "#457F37", "#2F5D34"]
    for i, g in enumerate(greens):
        y0 = 160 + i * 50
        b += hills(y0, 16, 0.22 + i * 0.02, i * 1.3, g, seed=i)
        for k in range(4):
            yy = y0 + 12 + k * 9
            b += f'<path d="M0,{yy} Q100,{yy-10} 200,{yy} T400,{yy}" fill="none" stroke="#ffffff" stroke-width="1.4" opacity="0.18"/>'
    # bungalow
    b += rect(260, 132, 60, 34, "#F4EFE6") + poly([(252, 134), (290, 108), (328, 134)], "#8E2B2B")
    b += rect(284, 146, 12, 20, "#5A3A2A")
    b += '<g fill="#fff" opacity="0.8"><ellipse cx="100" cy="70" rx="60" ry="14"/><ellipse cx="330" cy="50" rx="40" ry="10"/></g>'
    return svg(b, defs)


# --- Brand mark / app icon ------------------------------------------------------------------
G_PATH = "M262,152 A92,92 0 1,0 286,218 L206,218"  # geometric "G" on a 400 canvas


def brand_icon():
    """App icon: black square, gold geometric G (opaque, for iOS 1024 and store listings)."""
    b = rect(0, 0, W, H, "#111111")
    b += path(G_PATH, "none", f'stroke="{GOLD}" stroke-width="44" stroke-linecap="round" stroke-linejoin="round"')
    return svg(b)


def brand_mark():
    """Welcome-page mark: black circle with the same gold G (transparent corners)."""
    b = f'<circle cx="200" cy="200" r="200" fill="#111111"/>'
    b += path(G_PATH, "none", f'stroke="{GOLD}" stroke-width="44" stroke-linecap="round" stroke-linejoin="round"')
    return svg(b)


ART = {
    "att_petronas": petronas, "att_batu": batu, "att_genting": genting, "att_georgetown": georgetown,
    "att_skybridge": skybridge, "att_melaka": melaka, "att_cameron": cameron,
    "brand_icon": brand_icon, "brand_mark": brand_mark,
}

if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    for name, fn in ART.items():
        with open(os.path.join(OUT, name + ".svg"), "w") as f:
            f.write(fn())
    print("wrote", len(ART), "SVGs to", OUT)
