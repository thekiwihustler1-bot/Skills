#!/usr/bin/env python3
"""Generate the 16 coat-check boards for the design canvas."""
import os

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "project")

# Palette
G = "#1B1715"      # ground, warm charcoal
S = "#26201D"      # raised surface
S2 = "#312925"     # dialog / pressed
HL = "#3A302B"     # hairline
CR = "#F4EADB"     # cream text, primary button
MU = "#BBAA95"     # secondary text
CO = "#EE5A43"     # ticket stock, tint
INK = "#1A110E"    # numerals and text on ticket
INK2 = "#341A14"   # secondary text on ticket
BR = "#D6A548"     # brass stamps (attention only)
TINT = "rgba(244,234,219,0.10)"
SHADOW = "drop-shadow(0 6px 12px rgba(8,4,2,0.45))"

IOS = "-apple-system, BlinkMacSystemFont, 'SF Pro Text', Inter, system-ui, sans-serif"
AND = "Roboto, system-ui, sans-serif"
COND = "'Sofia Sans Extra Condensed', 'Arial Narrow', sans-serif"

FONTS_IOS = '<link rel="stylesheet" href="https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700&amp;family=Sofia+Sans+Extra+Condensed:wght@600;700;800&amp;display=swap">'
FONTS_AND = '<link rel="stylesheet" href="https://fonts.googleapis.com/css2?family=Roboto:wght@400;500;700&amp;family=Sofia+Sans+Extra+Condensed:wght@600;700;800&amp;display=swap">'

ICONS = {
    "chevL": '<path d="M15 5l-7 7 7 7"/>',
    "chevR": '<path d="M9 5l7 7-7 7"/>',
    "check": '<path d="M5 12.5l4.5 4.5L19 7.5"/>',
    "share": '<path d="M12 3v12M7 8l5-5 5 5"/><path d="M5 13v6a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2v-6"/>',
    "qr": '<rect x="3" y="3" width="7" height="7" rx="1"/><rect x="14" y="3" width="7" height="7" rx="1"/><rect x="3" y="14" width="7" height="7" rx="1"/><path d="M14 14h3v3M14 21h7v-4"/>',
    "plus": '<path d="M12 5v14M5 12h14"/>',
    "more": '<circle cx="12" cy="12" r="9.5"/><path d="M7.6 12h.01M12 12h.01M16.4 12h.01" stroke-width="2.6"/>',
    "moreV": '<path d="M12 5h.01M12 12h.01M12 19h.01" stroke-width="3"/>',
    "bell": '<path d="M6 8a6 6 0 0 1 12 0c0 7 3 9 3 9H3s3-2 3-9"/><path d="M10.3 21a1.94 1.94 0 0 0 3.4 0"/>',
    "undo": '<path d="M9 14L4 9l5-5"/><path d="M4 9h10.5a5.5 5.5 0 0 1 0 11H11"/>',
    "alert": '<path d="M10.3 3.9L1.8 18a2 2 0 0 0 1.7 3h17a2 2 0 0 0 1.7-3L13.7 3.9a2 2 0 0 0-3.4 0z"/><path d="M12 9v4M12 17h.01"/>',
    "arrowL": '<path d="M20 12H4M11 19l-7-7 7-7"/>',
    "eye": '<path d="M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7S2 12 2 12z"/><circle cx="12" cy="12" r="3"/>',
    "layers": '<path d="M12 3l9 5-9 5-9-5 9-5z"/><path d="M3 13l9 5 9-5"/>',
    "battery": '<rect x="2" y="7" width="17" height="10" rx="2"/><path d="M22 11v2M6 10v4"/>',
    "calendar": '<rect x="3" y="5" width="18" height="16" rx="2"/><path d="M16 3v4M8 3v4M3 10h18"/>',
    "clock": '<circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/>',
    "phone": '<rect x="6" y="2" width="12" height="20" rx="3"/><path d="M11 18h2"/>',
    "users": '<circle cx="9" cy="8" r="4"/><path d="M2 21a7 7 0 0 1 14 0"/><path d="M16 3.5a4 4 0 0 1 0 9M22 21a7 7 0 0 0-5-6.7"/>',
    "lockOpen": '<rect x="4" y="11" width="16" height="10" rx="2"/><path d="M8 11V7a4 4 0 0 1 7.5-2"/>',
    "x": '<path d="M6 6l12 12M18 6L6 18"/>',
}


def icon(name, size=20, color="currentColor", sw=2, style=""):
    return ('<svg width="%d" height="%d" viewBox="0 0 24 24" fill="none" stroke="%s" stroke-width="%s" '
            'stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="flex:none;%s">%s</svg>'
            % (size, size, color, sw, style, ICONS[name]))


# ---------------------------------------------------------------- ticket geometry

def body_path(p, h, n, s=2.5, gap=8, r=4):
    k = max(1, int((h - 2 * n) // gap))
    L = (h - 2 * n) / k
    d = "M%d,0 H%g A%g,%g 0 0 0 %g,%g" % (r, p - n, n, n, p, n)
    y = n
    for _ in range(k):
        a = y + L / 2 - s
        d += " V%.2f A%g,%g 0 0 0 %g,%.2f" % (a, s, s, p, a + 2 * s)
        y += L
    d += " V%g A%g,%g 0 0 0 %g,%g H%d A%d,%d 0 0 1 0,%d V%d A%d,%d 0 0 1 %d,0 Z" % (
        h - n, n, n, p - n, h, r, r, r, h - r, r, r, r, r)
    return d


def stub_path(sw, h, n, s=2.5, gap=8, r=4):
    k = max(1, int((h - 2 * n) // gap))
    L = (h - 2 * n) / k
    d = "M%g,0 H%g A%d,%d 0 0 1 %g,%d V%g A%d,%d 0 0 1 %g,%g H%g A%g,%g 0 0 0 0,%g" % (
        n, sw - r, r, r, sw, r, h - r, r, r, sw - r, h, n, n, n, h - n)
    y = h - n
    for _ in range(k):
        a = y - L / 2 + s
        d += " V%.2f A%g,%g 0 0 0 0,%.2f" % (a, s, s, a - 2 * s)
        y -= L
    d += " V%g A%g,%g 0 0 0 %g,0 Z" % (n, n, n, n)
    return d


def ticket(no, name, sub, state="whole", label="", w=350, h=88, tear=False, stamp=None,
           slot_time="", aria="", stub_icon=None):
    """state: whole | torn | back | off | void"""
    compact = h < 70
    p = round(w * 0.72)
    sw = w - p
    n = 5 if compact else 6
    dim = state in ("off", "void")
    fill = S if dim else CO
    stroke = ' stroke="%s" stroke-width="1"' % HL if dim else ""
    num_c = MU if dim else INK
    name_c = CR if dim else INK
    sub_c = MU if dim else INK2
    num_size = 30 if compact else 44
    name_size = 16 if compact else 17
    sub_size = 12 if compact else 13
    no_size = 11 if compact else 13
    out = ['<li aria-label="%s" style="position:relative;width:%dpx;height:%dpx;flex:none">' % (aria or ("Ticket " + no + ", " + name), w, h)]
    torn_now = state in ("torn", "off") and not tear
    out.append('<div%s style="position:absolute;left:0;top:0;width:%dpx;height:%dpx;%s">' % (' class="tearL"' if tear else "", p, h, "transform:translateX(-4px);" if torn_now else ""))
    out.append('<svg width="%d" height="%d" viewBox="0 0 %d %d" style="position:absolute;left:0;top:0;overflow:visible;filter:%s" aria-hidden="true"><path d="%s" fill="%s"%s></path></svg>'
               % (p, h, p, h, "none" if dim else SHADOW, body_path(p, h, n), fill, stroke))
    out.append('<div style="position:absolute;left:0;top:0;width:%dpx;height:%dpx;box-sizing:border-box;padding:0 12px 0 %dpx;display:flex;align-items:center;gap:%dpx">'
               % (p, h, 14 if compact else 16, 12 if compact else 14))
    out.append('<span style="display:flex;flex-direction:column;flex:none;font-family:%s;color:%s;line-height:1">'
               '<span style="font-size:%dpx;font-weight:700;letter-spacing:0.02em">No.</span>'
               '<span style="font-size:%dpx;font-weight:800;line-height:0.86;font-variant-numeric:tabular-nums;letter-spacing:-0.01em">%s</span></span>'
               % (COND, num_c, no_size, num_size, no))
    out.append('<span style="display:flex;flex-direction:column;gap:%dpx;min-width:0">'
               '<span style="font-size:%dpx;font-weight:600;color:%s;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;letter-spacing:-0.01em">%s</span>'
               % (1 if compact else 3, name_size, name_c, name))
    if sub:
        out.append('<span style="font-size:%dpx;font-weight:500;color:%s;white-space:nowrap;overflow:hidden;text-overflow:ellipsis">%s</span>' % (sub_size, sub_c, sub))
    out.append('</span></div>')
    if stamp:
        out.append('<span style="position:absolute;right:%dpx;top:%dpx;transform:rotate(-5deg);background:%s;color:%s;font-family:%s;font-weight:800;font-size:%dpx;letter-spacing:0.06em;text-transform:uppercase;padding:3px 8px 2px;border-radius:3px;box-shadow:0 2px 6px rgba(8,4,2,0.35)">%s</span>'
                   % (8, 5 if compact else 8, BR, INK, COND, 13 if compact else 15, stamp))
    out.append('</div>')
    # stub
    if state in ("back", "void"):
        lab_c = CR if state == "back" else MU
        out.append('<div style="position:absolute;left:%dpx;top:0;width:%dpx;height:%dpx">' % (p, sw, h))
        out.append('<svg width="%d" height="%d" viewBox="0 0 %d %d" style="position:absolute;left:0;top:0;overflow:visible" aria-hidden="true"><path d="%s" fill="none" stroke="rgba(244,234,219,0.32)" stroke-width="1.25" stroke-dasharray="4 4"></path></svg>'
                   % (sw, h, sw, h, stub_path(sw, h, n)))
        ic = icon("check", 14 if compact else 16, lab_c, 2.6) if state == "back" else ""
        out.append('<div style="position:absolute;inset:0;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:%dpx;text-align:center;padding-left:4px">'
                   '<span style="display:flex;align-items:center;gap:4px;font-family:%s;font-weight:700;font-size:%dpx;color:%s;line-height:1">%s%s</span>'
                   % (1 if compact else 3, COND, 15 if compact else 17, lab_c, ic, label))
        if slot_time:
            out.append('<span style="font-size:%dpx;color:%s;font-variant-numeric:tabular-nums">%s</span>' % (11 if compact else 12, MU, slot_time))
        out.append('</div></div>')
    else:
        transform = ""
        cls = ""
        if state in ("torn", "off") and not tear:
            transform = "transform:translate(6px,2px) rotate(2deg);"
        if tear:
            cls = ' class="tearR"'
        out.append('<div%s style="position:absolute;left:%dpx;top:0;width:%dpx;height:%dpx;transform-origin:0 100%%;%s">' % (cls, p, sw, h, transform))
        out.append('<svg width="%d" height="%d" viewBox="0 0 %d %d" style="position:absolute;left:0;top:0;overflow:visible;filter:%s" aria-hidden="true"><path d="%s" fill="%s"%s></path></svg>'
                   % (sw, h, sw, h, "none" if dim else SHADOW, stub_path(sw, h, n), fill, stroke))
        lab_col = BR if state == "off" else INK
        ic = icon(stub_icon, 14 if compact else 16, lab_col, 2.4) if stub_icon else ""
        out.append('<div style="position:absolute;inset:0;display:flex;align-items:center;justify-content:center;gap:4px;padding-left:4px;font-family:%s;font-weight:700;font-size:%dpx;color:%s;line-height:1;text-align:center">%s%s</div>'
                   % (COND, 16 if compact else 18, lab_col, ic, label))
        out.append('</div>')
    out.append('</li>')
    return "".join(out)


def tickets(items, gap=12):
    return '<ul style="display:flex;flex-direction:column;gap:%dpx;margin:0;padding:0;list-style:none">%s</ul>' % (gap, "".join(items))


def vticket(content_top, stub_html, w=350, h=300, stub_h=64, stock=CR):
    """Vertical ticket (recap). Perforation runs across, stub at the bottom."""
    p = h - stub_h
    n = 8
    # draw a horizontal ticket of size (h x w) and mirror it across the diagonal
    bd = body_path(p, w, n)
    sd = stub_path(stub_h, w, n)
    return ('<div style="position:relative;width:%dpx;height:%dpx;flex:none;color:%s">'
            '<svg width="%d" height="%d" viewBox="0 0 %d %d" style="position:absolute;left:0;top:0;filter:%s" aria-hidden="true">'
            '<path transform="matrix(0 1 1 0 0 0)" d="%s" fill="%s"></path>'
            '<path transform="matrix(0 1 1 0 0 %d)" d="%s" fill="%s"></path></svg>'
            '<div style="position:absolute;left:0;top:0;width:%dpx;height:%dpx;box-sizing:border-box;padding:20px 20px 16px;display:flex;flex-direction:column;gap:14px">%s</div>'
            '<div style="position:absolute;left:0;top:%dpx;width:%dpx;height:%dpx;box-sizing:border-box;padding:0 20px;display:flex;align-items:center;justify-content:space-between">%s</div>'
            '</div>') % (w, h, INK, w, h, w, h, SHADOW, bd, stock, p, sd, stock, w, p, content_top, p, w, stub_h, stub_html)


def recap_row(label, value, last=False):
    border = "" if last else "border-bottom:1px solid rgba(26,17,14,0.14);"
    return ('<div style="display:flex;align-items:baseline;justify-content:space-between;gap:12px;padding:7px 0;%s">'
            '<span style="font-size:15px;color:%s">%s</span>'
            '<span style="font-family:%s;font-weight:800;font-size:24px;line-height:1;font-variant-numeric:tabular-nums">%s</span></div>'
            % (border, INK2, label, COND, value))


# ---------------------------------------------------------------- chrome

def ios_status(time):
    return ('<div aria-hidden="true" style="height:54px;flex:none;box-sizing:border-box;padding:4px 30px 0 44px;display:flex;align-items:center;justify-content:space-between">'
            '<span style="font-size:17px;font-weight:600;letter-spacing:-0.01em;font-variant-numeric:tabular-nums">%s</span>'
            '<span style="display:flex;align-items:center;gap:6px">'
            '<svg width="18" height="12" viewBox="0 0 18 12" fill="currentColor"><rect x="0" y="8" width="3" height="4" rx="1"/><rect x="5" y="5.5" width="3" height="6.5" rx="1"/><rect x="10" y="3" width="3" height="9" rx="1"/><rect x="15" y="0" width="3" height="12" rx="1"/></svg>'
            '<svg width="16" height="12" viewBox="0 0 16 12" fill="currentColor"><path d="M8 2.6c2.2 0 4.2.8 5.7 2.2l1.2-1.3C13 1.7 10.6.8 8 .8S3 1.7 1.1 3.5l1.2 1.3C3.8 3.4 5.8 2.6 8 2.6zm0 3.6c1.2 0 2.3.4 3.2 1.2l1.2-1.3C11.2 5 9.7 4.4 8 4.4S4.8 5 3.6 6.1l1.2 1.3c.9-.8 2-1.2 3.2-1.2zM8 9.6l1.9-2c-.5-.4-1.2-.7-1.9-.7s-1.4.3-1.9.7z"/></svg>'
            '<svg width="27" height="13" viewBox="0 0 27 13" fill="none"><rect x="0.5" y="0.5" width="23" height="12" rx="3.5" stroke="currentColor" opacity="0.4"/><rect x="2" y="2" width="17" height="9" rx="2" fill="currentColor"/><path d="M25 4.5v4c.8-.3 1.3-1.1 1.3-2s-.5-1.7-1.3-2z" fill="currentColor" opacity="0.4"/></svg>'
            '</span></div>') % time


def android_status(time):
    return ('<div aria-hidden="true" style="height:40px;flex:none;box-sizing:border-box;padding:0 20px 0 24px;display:flex;align-items:center;justify-content:space-between;font-size:14px;font-weight:500">'
            '<span style="font-variant-numeric:tabular-nums">%s</span>'
            '<span style="display:flex;align-items:center;gap:6px">'
            '<svg width="16" height="16" viewBox="0 0 24 24" fill="currentColor"><path d="M12 6.5c3.4 0 6.4 1.3 8.7 3.4L22.5 8C19.7 5.4 16 3.8 12 3.8S4.3 5.4 1.5 8l1.8 1.9C5.6 7.8 8.6 6.5 12 6.5zm0 5.3c2 0 3.8.8 5.2 2l1.8-1.9c-1.9-1.7-4.3-2.8-7-2.8s-5.1 1.1-7 2.8l1.8 1.9c1.4-1.2 3.2-2 5.2-2zM12 20l3.3-3.5c-.9-.8-2-1.2-3.3-1.2s-2.4.4-3.3 1.2z"/></svg>'
            '<svg width="16" height="16" viewBox="0 0 24 24" fill="currentColor"><path d="M2 22h20V2z"/></svg>'
            '<svg width="16" height="16" viewBox="0 0 24 24" fill="currentColor"><path d="M9 2h6v2h2a1 1 0 0 1 1 1v16a1 1 0 0 1-1 1H7a1 1 0 0 1-1-1V5a1 1 0 0 1 1-1h2z"/></svg>'
            '</span></div>') % time


def home_indicator():
    return '<div aria-hidden="true" style="position:absolute;left:128px;bottom:8px;width:134px;height:5px;border-radius:3px;background:%s;opacity:0.9"></div>' % CR


def gesture_bar():
    return '<div aria-hidden="true" style="position:absolute;left:141px;bottom:8px;width:108px;height:4px;border-radius:2px;background:%s;opacity:0.7"></div>' % CR


def ios_nav(back=None, back_href=None, right=None, title=None):
    left = ""
    if back:
        tag = 'a href="%s"' % back_href if back_href else "button"
        end = "a" if back_href else "button"
        left = ('<%s style="height:44px;display:flex;align-items:center;gap:2px;margin-left:-8px;padding:0 8px 0 0;border:0;background:none;color:%s;text-decoration:none;font:inherit;font-size:17px;cursor:pointer">%s%s</%s>'
                % (tag, CO, icon("chevL", 24, CO, 2.4), back, end))
    mid = ('<span style="position:absolute;left:0;right:0;text-align:center;font-size:17px;font-weight:600;pointer-events:none">%s</span>' % title) if title else ""
    return ('<nav style="height:44px;flex:none;position:relative;display:flex;align-items:center;justify-content:space-between;padding:0 20px">%s%s<span style="display:flex;align-items:center">%s</span></nav>'
            % (left or "<span></span>", mid, right or ""))


def icon_btn(name, label, href=None, color=CO, size=24):
    tag = 'a href="%s"' % href if href else "button"
    end = "a" if href else "button"
    return ('<%s aria-label="%s" style="width:44px;height:44px;margin-right:-10px;display:flex;align-items:center;justify-content:center;border:0;background:none;color:%s;padding:0;cursor:pointer">%s</%s>'
            % (tag, label, color, icon(name, size, color, 2), end))


def large_title(text, size=42):
    return ('<h1 style="margin:0;font-family:%s;font-weight:800;font-size:%dpx;line-height:1;letter-spacing:-0.005em;text-wrap:balance">%s</h1>'
            % (COND, size, text))


def android_bar(title, back_href=None, right=None):
    nav = ""
    if back_href is not None:
        tag = 'a href="%s"' % back_href if back_href else "button"
        end = "a" if back_href else "button"
        nav = ('<%s aria-label="Back" style="width:48px;height:48px;margin-left:-12px;display:flex;align-items:center;justify-content:center;border:0;background:none;color:%s;padding:0;border-radius:24px;cursor:pointer">%s</%s>'
               % (tag, CR, icon("arrowL", 24, CR, 2), end))
    r = right or ""
    return ('<header style="height:64px;flex:none;display:flex;align-items:center;gap:4px;padding:0 16px">%s'
            '<span style="flex:1;font-size:22px;font-weight:400;white-space:nowrap;overflow:hidden;text-overflow:ellipsis">%s</span>%s</header>'
            % (nav, title, r))


def btn(label, kind="primary", href=None, icon_name=None, android=False, onclick=None, disabled_hole=None, extra=""):
    h = 52 if not android else 56
    radius = 14 if not android else 28
    if kind == "primary":
        bg, fg, border = CR, INK, "0"
    elif kind == "tinted":
        bg, fg, border = TINT, CR, "0"
    elif kind == "outlined":
        bg, fg, border = "transparent", CR, "1px solid #6B5B50"
    elif kind == "coral":
        bg, fg, border = CO, INK, "0"
    else:  # plain
        bg, fg, border = "transparent", CO, "0"
    ic = icon(icon_name, 20, fg, 2.2) if icon_name else ""
    style = ('height:%dpx;box-sizing:border-box;border-radius:%dpx;border:%s;background:%s;color:%s;text-decoration:none;'
             'display:flex;align-items:center;justify-content:center;gap:8px;font:inherit;font-size:%dpx;font-weight:%d;cursor:pointer;width:100%%;%s'
             % (h, radius, border, bg, fg, 17 if not android else 16, 600 if not android else 500, extra))
    if href:
        return '<a href="%s" style="%s">%s%s</a>' % (href, style, ic, label)
    oc = ' onClick="%s"' % onclick if onclick else ""
    return '<button%s style="%s">%s%s</button>' % (oc, style, ic, label)


def caption(text, color=MU):
    return '<p style="margin:0;text-align:center;font-size:13px;line-height:1.4;color:%s">%s</p>' % (color, text)


def headline(text, body=None, android=False):
    out = '<div style="display:flex;flex-direction:column;gap:6px">'
    out += '<h2 style="margin:0;font-size:%dpx;font-weight:%d;line-height:1.2;letter-spacing:-0.01em;text-wrap:balance">%s</h2>' % (22, 600 if not android else 500, text)
    if body:
        out += '<p style="margin:0;font-size:%dpx;line-height:1.45;color:%s;text-wrap:pretty">%s</p>' % (16 if not android else 15, MU, body)
    return out + "</div>"


def group(rows, radius=12):
    out = '<div style="background:%s;border-radius:%dpx;display:flex;flex-direction:column;overflow:hidden">' % (S, radius)
    for i, r in enumerate(rows):
        if i:
            out += '<div aria-hidden="true" style="height:1px;background:%s;margin-left:16px"></div>' % HL
        out += r
    return out + "</div>"


def row(title, sub=None, trailing="", href=None, onclick=None, lead="", pad="12px 16px", min_h=48, extra_attr=""):
    tag, end = ("div", "div")
    attrs = ""
    if href:
        tag, end, attrs = "a", "a", ' href="%s"' % href
    elif onclick:
        tag, end, attrs = "button", "button", ' onClick="%s"' % onclick
    style = ('min-height:%dpx;box-sizing:border-box;padding:%s;display:flex;align-items:center;gap:12px;color:%s;text-decoration:none;'
             'border:0;background:none;width:100%%;text-align:left;font:inherit;cursor:%s'
             % (min_h, pad, CR, "pointer" if (href or onclick) else "default"))
    s = '<span style="flex:1;min-width:0;display:flex;flex-direction:column;gap:2px"><span style="font-size:17px;letter-spacing:-0.01em">%s</span>' % title
    if sub:
        s += '<span style="font-size:14px;line-height:1.35;color:%s">%s</span>' % (MU, sub)
    s += "</span>"
    return '<%s%s%s style="%s">%s%s%s</%s>' % (tag, attrs, extra_attr, style, lead, s, trailing, end)


def section_head(text, android=False):
    return '<h2 style="margin:0 0 8px;font-size:%dpx;font-weight:600;letter-spacing:-0.01em">%s</h2>' % (20 if not android else 16, text)


def footnote(text, pad="0 16px"):
    return '<p style="margin:8px 0 0;padding:%s;font-size:13px;line-height:1.4;color:%s">%s</p>' % (pad, MU, text)


def toggle(on_hole=None, on=True):
    if on_hole:
        return ('<span aria-hidden="true" style="width:51px;height:31px;flex:none;border-radius:16px;background:{{%s.track}};position:relative;transition:background 200ms">'
                '<span style="position:absolute;top:2px;left:{{%s.knob}};width:27px;height:27px;border-radius:14px;background:#FFFFFF;box-shadow:0 2px 4px rgba(0,0,0,0.3);transition:left 200ms cubic-bezier(0.16,1,0.3,1)"></span></span>') % (on_hole, on_hole)
    return ('<span aria-hidden="true" style="width:51px;height:31px;flex:none;border-radius:16px;background:%s;position:relative">'
            '<span style="position:absolute;top:2px;left:%dpx;width:27px;height:27px;border-radius:14px;background:#FFFFFF;box-shadow:0 2px 4px rgba(0,0,0,0.3)"></span></span>') % (CO if on else "#4A3F39", 22 if on else 2)


def m3_switch(hole):
    return ('<span aria-hidden="true" style="width:52px;height:32px;flex:none;box-sizing:border-box;border-radius:16px;background:{{%s.track}};border:2px solid {{%s.border}};position:relative;transition:background 200ms">'
            '<span style="position:absolute;top:50%%;left:{{%s.knob}};width:{{%s.size}};height:{{%s.size}};transform:translateY(-50%%);border-radius:14px;background:{{%s.thumb}};transition:left 200ms cubic-bezier(0.16,1,0.3,1)"></span></span>') % ((hole,) * 6)


# ---------------------------------------------------------------- page

DEFAULT_SCRIPT = """class Component extends DCLogic {
renderVals() {
return {};
}
}"""

TEAR_CSS = """
@keyframes tearL{from{transform:none}to{transform:translateX(-4px)}}
@keyframes tearR{from{transform:none}to{transform:translate(6px,2px) rotate(2deg)}}
.tearL{animation:tearL 900ms cubic-bezier(0.16,1,0.3,1) 700ms both}
.tearR{animation:tearR 900ms cubic-bezier(0.16,1,0.3,1) 700ms both}
@media (prefers-reduced-motion:reduce){.tearL,.tearR{animation-duration:1ms}}
"""


def page(fname, title, body, android=False, script=None, css=""):
    fonts = FONTS_AND if android else FONTS_IOS
    family = AND if android else IOS
    html = """<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<title>%s</title>
<script src="./support.js"></script>
</head>
<body>
<x-dc>
<helmet>
%s
<style>
body{margin:0;background:%s}
a{color:%s}
button{font:inherit}
::selection{background:%s;color:%s}
:focus-visible{outline:2px solid %s;outline-offset:2px}
%s
</style>
</helmet>
<div style="width:390px;height:844px;box-sizing:border-box;position:relative;background:%s;color:%s;font-family:%s;display:flex;flex-direction:column;overflow:hidden;-webkit-font-smoothing:antialiased">
%s
%s
</div>
</x-dc>
<script type="text/x-dc" data-dc-script data-props='{"$preview":{"width":390,"height":844}}'>
%s
</script>
</body>
</html>
""" % (title, fonts, G, CO, CO, INK, CR, css, G, CR, family, body, gesture_bar() if android else home_indicator(), script or DEFAULT_SCRIPT)
    with open(os.path.join(OUT, fname), "w") as f:
        f.write(html)


def main_col(inner, pad="0 20px 34px", gap=20):
    return '<main style="flex:1;min-height:0;display:flex;flex-direction:column;gap:%dpx;padding:%s">%s</main>' % (gap, pad, inner)


def spacer():
    return '<div style="flex:1"></div>'


def stack(*parts, gap=10):
    return '<div style="display:flex;flex-direction:column;gap:%dpx">%s</div>' % (gap, "".join(parts))


def chevron():
    return icon("chevR", 18, MU, 2.2)


# ================================================================= boards

# 1 · Home
recent = lambda no, title, sub, dur, href: row(
    title, sub,
    '<span style="font-size:17px;color:%s;font-variant-numeric:tabular-nums">%s</span>' % (MU, dur),
    href=href,
    lead=('<span aria-hidden="true" style="width:34px;height:44px;flex:none;border-radius:3px;background:%s;color:%s;display:flex;flex-direction:column;align-items:center;justify-content:center;'
          'font-family:%s;line-height:1;box-shadow:0 3px 8px rgba(8,4,2,0.4)"><span style="font-size:9px;font-weight:700">No.</span><span style="font-size:17px;font-weight:800;font-variant-numeric:tabular-nums">%s</span></span>') % (CO, INK, COND, no),
    pad="10px 16px", min_h=64)

page("Main.dc.html", "Home", ios_status("7:52") + main_col(
    '<div style="height:8px"></div>' +
    stack(large_title("Phones down"),
          '<p style="margin:0;font-size:17px;line-height:1.45;color:%s;text-wrap:pretty">Lock the social apps on every phone at the table. They come back only when everyone says so.</p>' % MU, gap=10) +
    '<div style="display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:10px">%s%s</div>' % (
        btn("Start a session", href="Create.dc.html"), btn("Join with a code", "tinted", href="AndroidSetup.dc.html")) +
    '<div style="height:6px"></div>' +
    '<section>' + section_head("Start from") + group([
        row("Date night", None, '<span style="color:%s;font-size:17px">2 people</span>%s' % (MU, chevron()), href="Create.dc.html"),
        row("Dinner with friends", None, '<span style="color:%s;font-size:17px">Up to 12</span>%s' % (MU, chevron()), href="GroupSetup.dc.html"),
        row("Family time", None, '<span style="color:%s;font-size:17px">At home</span>%s' % (MU, chevron())),
        row("Study hall", None, '<span style="color:%s;font-size:17px">Heads down</span>%s' % (MU, chevron())),
    ]) + '</section>',
    gap=18))

# 2 · New session
CREATE_SCRIPT = """class Component extends DCLogic {
constructor(props) {
super(props);
this.state = { name: 'Date night', mode: 'social', emergency: true };
}
renderVals() {
const list = [
{ id: 'social', title: 'All social media', sub: 'Instagram, TikTok, Snapchat, X and more' },
{ id: 'custom', title: 'Each person picks', sub: 'Everyone chooses apps on their own phone' }
];
const modes = list.map((m) => {
const on = this.state.mode === m.id;
return Object.assign({}, m, { on: on, mark: on ? '1' : '0', pick: () => this.setState({ mode: m.id }) });
});
const e = this.state.emergency;
return {
name: this.state.name,
setName: (ev) => this.setState({ name: ev.target.value }),
modes: modes,
emergency: { on: e, track: e ? '#EE5A43' : '#4A3F39', knob: e ? '22px' : '2px', sub: e ? 'Allowed. Everyone gets alerted.' : 'Off. Nobody can leave early.' },
toggleEmergency: () => this.setState({ emergency: !e })
};
}
}"""

mode_rows = ('<sc-for list="{{modes}}" as="mode" hint-placeholder-count="2">'
             '<button role="radio" aria-checked="{{mode.on}}" onClick="{{mode.pick}}" style="min-height:64px;box-sizing:border-box;padding:10px 16px;display:flex;align-items:center;gap:12px;border:0;border-bottom:1px solid %s;background:none;color:%s;width:100%%;text-align:left;cursor:pointer">'
             '<span style="flex:1;min-width:0;display:flex;flex-direction:column;gap:2px"><span style="font-size:17px">{{mode.title}}</span><span style="font-size:14px;color:%s">{{mode.sub}}</span></span>'
             '<span style="opacity:{{mode.mark}};display:flex">%s</span></button></sc-for>') % (HL, CR, MU, icon("check", 22, CO, 2.6))

page("Create.dc.html", "New session", ios_status("7:53") + ios_nav("Home", "Main.dc.html", title="New session") + main_col(
    '<section><label for="session-name" style="display:block;margin:0 0 6px 16px;font-size:13px;color:%s">Session name</label>' % MU +
    '<input id="session-name" value="{{name}}" onChange="{{setName}}" style="width:100%%;height:48px;box-sizing:border-box;border-radius:12px;border:0;background:%s;color:%s;padding:0 16px;font:inherit;font-size:17px;caret-color:%s">' % (S, CR, CO) +
    '</section>' +
    '<section><label for="your-name" style="display:block;margin:0 0 6px 16px;font-size:13px;color:%s">Your name</label>' % MU +
    '<input id="your-name" value="Alex" style="width:100%%;height:48px;box-sizing:border-box;border-radius:12px;border:0;background:%s;color:%s;padding:0 16px;font:inherit;font-size:17px;caret-color:%s">' % (S, CR, CO) +
    footnote("The others see this on your ticket. Everyone chooses what to lock on their own phone when they join.") + '</section>' +
    '<section><h2 style="margin:0 0 6px 16px;font-size:13px;font-weight:400;color:%s">How it ends</h2>' % MU + group([
        row("Everyone hands back their ticket", "Can't be changed once phones lock"),
        row("Safety release", "After 6 hours, if nobody has handed back", '<span style="color:%s;font-size:17px">6 h</span>%s' % (MU, chevron())),
        '<button role="switch" aria-checked="{{emergency.on}}" onClick="{{toggleEmergency}}" style="min-height:56px;box-sizing:border-box;padding:10px 16px;display:flex;align-items:center;gap:12px;border:0;background:none;color:%s;width:100%%;text-align:left;cursor:pointer">'
        '<span style="flex:1;min-width:0;display:flex;flex-direction:column;gap:2px"><span style="font-size:17px">Emergency unlock</span><span style="font-size:14px;color:%s">{{emergency.sub}}</span></span>%s</button>' % (CR, MU, toggle("emergency")),
    ]) + '</section>' + spacer() + btn("Create and invite", href="Lobby.dc.html"),
    pad="8px 20px 34px", gap=24), script=CREATE_SCRIPT)

# 3 · Lobby  (first viewport of the contract)
code_block = ('<div style="display:flex;align-items:flex-end;justify-content:space-between;gap:12px">'
              '<div style="display:flex;flex-direction:column;gap:4px"><span style="font-size:15px;color:%s">Code to read aloud</span>'
              '<span style="font-family:%s;font-weight:800;font-size:40px;line-height:0.9;letter-spacing:0.05em;font-variant-numeric:tabular-nums">520&#8201;041</span></div>'
              '<div style="display:flex;gap:8px">'
              '<button aria-label="Share invite link" style="width:44px;height:44px;border-radius:22px;border:0;background:%s;color:%s;display:flex;align-items:center;justify-content:center;cursor:pointer">%s</button>'
              '</div></div>') % (MU, COND, TINT, CR, icon("share", 20, CR))

invite_slot = ('<li><button style="width:100%%;height:60px;box-sizing:border-box;border-radius:4px;border:1.25px dashed rgba(244,234,219,0.32);background:none;color:%s;display:flex;align-items:center;justify-content:center;gap:8px;font:inherit;font-size:17px;font-weight:600;cursor:pointer">'
               '%sInvite someone<span style="font-weight:400;color:%s">up to 12</span></button></li>') % (CR, icon("plus", 20, CR, 2.2), MU)

page("Lobby.dc.html", "Lobby", ios_status("7:56") + ios_nav("Back", "Create.dc.html") + main_col(
    large_title("Date night") + code_block +
    tickets([ticket("041", "Alex (you)", "iPhone · 4 apps", "whole", "Ready", stub_icon="check", aria="Ticket 041, Alex, you, iPhone, 4 apps, ready"),
             ticket("042", "Jordan", "Samsung · 5 apps", "whole", "Ready", stub_icon="check", aria="Ticket 042, Jordan, Samsung, 5 apps, ready"),
             invite_slot]) +
    '<p style="margin:0;font-size:15px;line-height:1.45;color:%s">Nobody gets their apps back until every ticket is handed back.</p>' % MU +
    spacer() + stack(btn("Lock everyone's apps", href="Locked.dc.html"), caption("Both phones lock at the same moment.")),
    pad="0 20px 34px", gap=22))

# 4 · Locked  (the tear plays on arrival)
LOCKED_SCRIPT = """class Component extends DCLogic {
constructor(props) {
super(props);
this.state = { secs: 4360 };
}
componentDidMount() {
this.timer = setInterval(() => this.setState((s) => ({ secs: s.secs + 1 })), 1000);
}
componentWillUnmount() {
clearInterval(this.timer);
}
renderVals() {
const t = this.state.secs;
const h = Math.floor(t / 3600);
const m = Math.floor((t % 3600) / 60);
const s = t % 60;
const pad = (n) => (n < 10 ? '0' + n : '' + n);
return { time: h + ':' + pad(m) + ':' + pad(s) };
}
}"""

page("Locked.dc.html", "Locked", ios_status("9:10") + ios_nav(right=icon_btn("more", "Session details")) + main_col(
    stack(large_title("Date night"),
          '<p style="margin:0;font-size:17px;color:%s">Locked together for <span style="color:%s;font-weight:600;font-variant-numeric:tabular-nums">1h 12m</span></p>' % (MU, CR), gap=8) +
    tickets([ticket("041", "Alex (you)", "iPhone · 4 apps", "torn", "Locked", tear=True, aria="Ticket 041, Alex, you, locked"),
             ticket("042", "Jordan", "Samsung · 5 apps", "torn", "Locked", tear=True, aria="Ticket 042, Jordan, locked")], gap=14) +
    footnote("Calls, messages, maps and camera still work.") +
    spacer() + stack(btn("Hand back my ticket", "tinted", href="Requested.dc.html"), caption("Nothing unlocks until Jordan hands theirs back too.")),
    pad="0 20px 34px", gap=24), css=TEAR_CSS)

# 5 · Shield (system template: icon, title, subtitle, two buttons, colours)
shield_icon = ('<svg width="88" height="88" viewBox="0 0 88 88" aria-hidden="true"><g transform="rotate(-8 44 44)">'
               '<path d="M8,22 H58 A6,6 0 0 0 70,22 H78 A2,2 0 0 1 80,24 V64 A2,2 0 0 1 78,66 H70 A6,6 0 0 0 58,66 H8 A2,2 0 0 1 6,64 V24 A2,2 0 0 1 8,22 Z" fill="%s"></path>'
               '<path d="M64 31 V57" stroke="%s" stroke-width="2" stroke-dasharray="2 3"></path>'
               '<text x="31" y="53" text-anchor="middle" font-family="Sofia Sans Extra Condensed, sans-serif" font-weight="800" font-size="24" fill="%s">041</text></g></svg>') % (CO, G, INK)
page("Shield.dc.html", "Opening a locked app", ios_status("9:10") + main_col(
    '<div style="flex:1;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:14px;text-align:center;padding:0 12px 60px">' +
    shield_icon +
    '<h1 style="margin:6px 0 0;font-size:22px;font-weight:600;line-height:1.25">Instagram is checked in</h1>'
    '<p style="margin:0;font-size:17px;line-height:1.4;color:%s;text-wrap:balance">It comes back when you and Jordan both hand back your tickets.</p></div>' % MU +
    stack(btn("OK", href="Locked.dc.html"), btn("Hand back my ticket", "plain", href="Requested.dc.html", extra="color:%s" % CR), gap=6),
    pad="0 24px 34px", gap=0))

# 6 · Release requested (Alex)
REQ_SCRIPT = """class Component extends DCLogic {
constructor(props) {
super(props);
this.state = { nudged: false };
}
renderVals() {
const n = this.state.nudged;
return {
nudgeLabel: n ? 'Jordan was nudged' : 'Nudge Jordan',
nudge: () => this.setState({ nudged: true })
};
}
}"""
page("Requested.dc.html", "Release requested", ios_status("9:42") + ios_nav(right=icon_btn("more", "Session details")) + main_col(
    large_title("Date night") +
    headline("Waiting on Jordan", "You handed back your ticket at 9:41 PM. Nothing unlocks until Jordan hands theirs back too.") +
    tickets([ticket("041", "Alex (you)", "iPhone · 4 apps", "back", "Handed back", slot_time="9:41 PM", aria="Ticket 041, Alex, you, handed back at 9:41 PM"),
             ticket("042", "Jordan", "Samsung · 5 apps", "torn", "Holding", aria="Ticket 042, Jordan, still holding")], gap=14) +
    spacer() + stack(btn("{{nudgeLabel}}", onclick="{{nudge}}", icon_name="bell"),
                     btn("Take my ticket back", "tinted", href="Locked.dc.html", icon_name="undo"),
                     '<button style="height:44px;border:0;background:none;color:%s;font:inherit;font-size:15px;cursor:pointer">Emergency? Unlock now and tell Jordan</button>' % CO, gap=10),
    pad="0 20px 26px", gap=22), script=REQ_SCRIPT)

# 7 · Approve release (Jordan, Samsung)
APPROVE_SCRIPT = """class Component extends DCLogic {
constructor(props) {
super(props);
this.state = { snoozed: false };
}
renderVals() {
const s = this.state.snoozed;
return {
notYetLabel: s ? 'Alex will hear back at 10:11 PM' : 'Not yet, 15 more minutes',
notYet: () => this.setState({ snoozed: true })
};
}
}"""
AW = 358
page("Approve.dc.html", "Approve release", android_status("9:56") + android_bar("Date night", right=icon_btn("moreV", "More options", color=CR)) + main_col(
    '<h1 style="margin:4px 0 0;font-family:%s;font-weight:800;font-size:38px;line-height:1;text-wrap:balance">Alex is ready to wrap up</h1>' % COND +
    '<p style="margin:0;font-size:16px;line-height:1.5;color:%s">Alex handed back their ticket. You\'ve been together 1h 58m. If you hand yours back too, the session ends and your 5 apps unlock right away.</p>' % MU +
    tickets([ticket("041", "Alex", "iPhone · 4 apps", "back", "Handed back", w=AW, slot_time="9:41 PM", aria="Ticket 041, Alex, handed back"),
             ticket("042", "You", "Samsung · 5 apps", "torn", "Your call", w=AW, aria="Ticket 042, you, your call")], gap=14) +
    spacer() + stack(btn("Hand back my ticket", href="Complete.dc.html", android=True),
                     btn("{{notYetLabel}}", "outlined", onclick="{{notYet}}", android=True),
                     caption("Alex sees your answer right away."), gap=12),
    pad="0 16px 32px", gap=18), android=True, script=APPROVE_SCRIPT)

# 8 · Session complete (Alex)
recap_top = ('<div style="display:flex;flex-direction:column;gap:2px"><span style="font-family:%s;font-weight:800;font-size:30px;line-height:1">Date night</span>'
             '<span style="font-size:14px;color:%s">Friday · Alex and Jordan · 7:58 to 10:02 PM</span></div>'
             '<div style="display:flex;flex-direction:column">%s%s%s%s</div>') % (
    COND, INK2,
    recap_row("Together, phones down", "2h 04m"),
    recap_row("Lasted to the end", "2 of 2"),
    recap_row("Tries to open a locked app", "7"),
    recap_row("Zero tries all night", "Jordan", last=True))
recap_stub = ('<span style="font-family:%s;font-weight:800;font-size:22px;font-variant-numeric:tabular-nums">No. 041 &amp; 042</span>'
              '<span style="font-size:13px;color:%s">Code 520 041</span>') % (COND, INK2)
page("Complete.dc.html", "Session complete", ios_status("10:03") + main_col(
    '<div style="height:8px"></div>' +
    stack(large_title("Your apps are back"),
          '<p style="margin:0;font-size:17px;line-height:1.45;color:%s">You both handed back your tickets.</p>' % MU, gap=8) +
    vticket(recap_top, recap_stub, h=318) +
    spacer() + btn("Done", href="Main.dc.html"),
    pad="0 20px 34px", gap=22))

# 9 · Joining on Android (Jordan)
SETUP_SCRIPT = """class Component extends DCLogic {
constructor(props) {
super(props);
this.state = { battery: false };
}
renderVals() {
const done = this.state.battery;
return {
battery: done,
batteryTodo: !done,
fixBattery: () => this.setState({ battery: true }),
joinBg: done ? '#F4EADB' : 'rgba(244,234,219,0.12)',
joinFg: done ? '#1A110E' : 'rgba(244,234,219,0.45)',
stubLabel: done ? 'Ready' : 'Setting up',
caption: done ? 'All set. Your lock will hold.' : 'Finish step 3 to check in.'
};
}
}"""


def perm(icon_name, title, sub, trailing, below=""):
    return ('<div style="min-height:72px;box-sizing:border-box;padding:12px 16px;display:flex;align-items:center;gap:16px">%s'
            '<span style="flex:1;min-width:0;display:flex;flex-direction:column;gap:2px"><span style="font-size:16px">%s</span><span style="font-size:14px;line-height:1.4;color:%s">%s</span>%s</span>%s</div>'
            % (icon(icon_name, 24, MU, 1.8), title, MU, sub, below, trailing))


allowed = '<span style="display:flex;align-items:center;gap:4px;font-size:14px;font-weight:500;color:%s">%sAllowed</span>' % (CO, icon("check", 18, CO, 2.6))
battery_trailing = '<sc-if value="{{battery}}" hint-placeholder-val="{{ false }}">%s</sc-if>' % allowed
battery_below = ('<sc-if value="{{batteryTodo}}" hint-placeholder-val="{{ true }}"><button onClick="{{fixBattery}}" style="align-self:flex-start;margin-top:8px;height:40px;padding:0 16px;border-radius:20px;border:0;background:%s;color:%s;font:inherit;font-size:14px;font-weight:500;cursor:pointer;white-space:nowrap">Open battery settings</button></sc-if>') % ("rgba(238,90,67,0.18)", CO)

jordan_setup_ticket = ticket("042", "Jordan (you)", "Samsung", "whole", "{{stubLabel}}", w=AW, h=56, aria="Your ticket, 042")
page("AndroidSetup.dc.html", "Joining on Android", android_status("7:55") + android_bar("Join Date night", back_href="Main.dc.html") + main_col(
    stack('<p style="margin:0;font-size:15px;color:%s">Alex invited you. This is your ticket.</p>' % MU, tickets([jordan_setup_ticket]), gap=10) +
    headline("Set up this phone", "Android needs three permissions so the lock can work. You only do this once.", android=True) +
    group([perm("eye", "Usage access", "See which app is open", allowed),
           perm("layers", "Display over other apps", "Show the lock screen", allowed),
           perm("battery", "Battery: Unrestricted", "Samsung's battery saver can switch the lock off", battery_trailing, battery_below)], radius=16) +
    group([row("Your 5 apps", "Instagram, TikTok, Snapchat, Facebook, YouTube",
               '<button style="height:40px;padding:0 12px;border:0;background:none;color:%s;font:inherit;font-size:14px;font-weight:500;cursor:pointer">Change</button>' % CO, min_h=72)], radius=16) +
    spacer() + stack('<button style="height:56px;border-radius:28px;border:0;background:{{joinBg}};color:{{joinFg}};font:inherit;font-size:16px;font-weight:500;cursor:pointer;width:100%">Check in</button>',
                     caption("{{caption}}"), gap=10),
    pad="0 16px 30px", gap=18), android=True, script=SETUP_SCRIPT)

# 10 · A partner's lock turned off (Alex)
page("LockOff.dc.html", "A partner's lock turned off", ios_status("9:12") + ios_nav(right=icon_btn("more", "Session details")) + main_col(
    large_title("Date night") +
    '<div style="display:flex;gap:12px;align-items:flex-start">%s%s</div>' % (
        icon("alert", 24, BR, 2, "margin-top:1px"),
        headline("Jordan's lock was turned off", "The lock lost permission on Jordan's Samsung at 9:12 PM, so their apps aren't locked anymore. Yours still are.")) +
    tickets([ticket("041", "Alex (you)", "iPhone · 4 apps", "torn", "Locked", aria="Ticket 041, Alex, you, locked"),
             ticket("042", "Jordan", "Samsung", "off", "Off", stamp="Lock off", aria="Ticket 042, Jordan, lock is off")], gap=14) +
    spacer() + stack(btn("Hand back my ticket", "tinted", href="Requested.dc.html"), caption("Nothing unlocks until Jordan hands theirs back too."),
                     btn("Emergency unlock", "plain", extra="color:%s" % CO)),
    pad="0 20px 34px", gap=22))

# 11 · Everyone released (Alex)
page("Unlock.dc.html", "Everyone released", ios_status("10:02") + main_col(
    '<div style="height:8px"></div>' +
    stack(large_title("Every ticket is back"),
          '<p style="margin:0;font-size:17px;line-height:1.45;color:%s">Jordan handed theirs back at 10:02 PM. Unlock your apps on this iPhone to finish.</p>' % MU, gap=8) +
    tickets([ticket("041", "Alex (you)", "iPhone · 4 apps", "back", "Handed back", slot_time="9:41 PM"),
             ticket("042", "Jordan", "Samsung · unlocked", "back", "Handed back", slot_time="10:02 PM")], gap=14) +
    spacer() + stack(btn("Unlock my apps", href="Complete.dc.html", icon_name="lockOpen"), caption("On iPhone, apps unlock here, in this app.")),
    pad="0 20px 34px", gap=24))

# 12 · Group dinner — waiting on 2 of 6 (Alex)
GROUP_SCRIPT = """class Component extends DCLogic {
constructor(props) {
super(props);
this.state = { nudged: false };
}
renderVals() {
return {
nudgeLabel: this.state.nudged ? 'Sam and Chris were nudged' : 'Nudge Sam and Chris',
nudge: () => this.setState({ nudged: true })
};
}
}"""
GT = lambda no, name, sub, st, lab, t="", stamp=None: ticket(no, name, sub, st, lab, h=56, slot_time=t, stamp=stamp)
page("Group.dc.html", "Group dinner, waiting on 2 of 6", ios_status("9:30") + ios_nav(right=icon_btn("more", "Session details")) + main_col(
    large_title("Dinner at Maya's") +
    headline("Waiting on 2 of 6", "The table unlocks when everyone hands back their ticket. 2h 10m together so far.") +
    tickets([GT("111", "Sam", "iPhone", "torn", "Holding"),
             GT("112", "Chris", "Samsung", "torn", "Holding"),
             GT("108", "Alex (you)", "iPhone", "back", "Handed back"),
             GT("107", "Maya", "Pixel", "back", "Handed back"),
             GT("109", "Dev", "iPhone", "back", "Handed back"),
             GT("110", "Priya", "Galaxy", "back", "Handed back")], gap=8) +
    '<p style="margin:0;font-size:15px;line-height:1.45;color:%s">Phone stack is still standing. First to unlock pays the bill.</p>' % MU +
    spacer() + stack(btn("{{nudgeLabel}}", onclick="{{nudge}}", icon_name="bell"), btn("Take my ticket back", "tinted", icon_name="undo")),
    pad="0 20px 34px", gap=16), script=GROUP_SCRIPT)

# 13 · Group setup with the phone stack game (Maya, Pixel)
GS_SCRIPT = """class Component extends DCLogic {
constructor(props) {
super(props);
this.state = { name: "Dinner at Maya's", game: true, stake: 'bill' };
}
renderVals() {
const g = this.state.game;
const stakes = [
{ id: 'bill', label: 'Pays the bill' },
{ id: 'dessert', label: 'Buys dessert' },
{ id: 'dishes', label: 'Washes up' }
].map((s) => {
const on = this.state.stake === s.id;
return Object.assign({}, s, {
on: on,
bg: on ? 'rgba(238,90,67,0.18)' : 'transparent',
fg: on ? '#F4EADB' : '#BBAA95',
pick: () => this.setState({ stake: s.id })
});
});
return {
name: this.state.name,
setName: (e) => this.setState({ name: e.target.value }),
game: { on: g, track: g ? '#EE5A43' : '#312925', border: g ? '#EE5A43' : '#6B5B50', knob: g ? '22px' : '6px', size: g ? '24px' : '16px', thumb: g ? '#1A110E' : '#BBAA95' },
gameOn: g,
toggleGame: () => this.setState({ game: !g }),
stakes: stakes
};
}
}"""
seg = ('<div role="radiogroup" aria-label="The loser" style="display:grid;grid-template-columns:repeat(3,minmax(0,1fr));border:1px solid #6B5B50;border-radius:20px;overflow:hidden">'
       '<sc-for list="{{stakes}}" as="s" hint-placeholder-count="3">'
       '<button role="radio" aria-checked="{{s.on}}" onClick="{{s.pick}}" style="height:40px;border:0;border-right:1px solid #6B5B50;background:{{s.bg}};color:{{s.fg}};font:inherit;font-size:14px;font-weight:500;cursor:pointer;white-space:nowrap">{{s.label}}</button>'
       '</sc-for></div>')
page("GroupSetup.dc.html", "Group session setup", android_status("7:14") + android_bar("New group session", back_href="Main.dc.html") + main_col(
    '<label style="position:relative;display:block"><span style="position:absolute;left:12px;top:-8px;padding:0 4px;background:%s;font-size:12px;color:%s">Session name</span>' % (G, CO) +
    '<input value="{{name}}" onChange="{{setName}}" style="width:100%%;height:56px;box-sizing:border-box;border-radius:4px;border:2px solid %s;background:none;color:%s;padding:0 14px;font:inherit;font-size:16px;caret-color:%s"></label>' % (CO, CR, CO) +
    group([row("Everyone hands back their ticket", "Up to 12 people. Safety release after 6 hours.", lead=icon("users", 24, MU, 1.8), min_h=72)], radius=16) +
    '<section style="display:flex;flex-direction:column;gap:12px"><h2 style="margin:0;font-size:14px;font-weight:500;color:%s">Optional</h2>' % MU +
    '<div style="background:%s;border-radius:16px;padding:4px 0 16px;display:flex;flex-direction:column;gap:12px">' % S +
    '<button role="switch" aria-checked="{{game.on}}" onClick="{{toggleGame}}" style="min-height:72px;box-sizing:border-box;padding:12px 16px;display:flex;align-items:center;gap:16px;border:0;background:none;color:%s;width:100%%;text-align:left;cursor:pointer">' % CR +
    '<span style="flex:1;display:flex;flex-direction:column;gap:2px"><span style="font-size:16px">Phone stack game</span><span style="font-size:14px;color:%s">First person to unlock loses</span></span>%s</button>' % (MU, m3_switch("game")) +
    '<sc-if value="{{gameOn}}" hint-placeholder-val="{{ true }}"><div style="padding:0 16px;display:flex;flex-direction:column;gap:10px"><span style="font-size:14px;color:%s">The loser…</span>%s'
    '<p style="margin:0;font-size:13px;line-height:1.45;color:%s">Emergency unlocks and turning the lock off both count. Trying to open a locked app doesn\'t.</p></div></sc-if>' % (MU, seg, MU) +
    '</div></section>' +
    spacer() + btn("Create and invite the table", href="Group.dc.html", android=True),
    pad="8px 16px 32px", gap=20), android=True, script=GS_SCRIPT)

# 14 · Emergency unlock warning (Chris, Samsung) — a dialog, because the choice costs the bill
bg_tickets = tickets([ticket("112", "Chris (you)", "Samsung", "torn", "Locked", w=AW, h=56),
                      ticket("107", "Maya", "Pixel", "torn", "Locked", w=AW, h=56),
                      ticket("108", "Alex", "iPhone", "torn", "Locked", w=AW, h=56),
                      ticket("109", "Dev", "iPhone", "torn", "Locked", w=AW, h=56)], gap=8)
dialog = ('<div role="alertdialog" aria-labelledby="dlg-title" style="position:absolute;left:39px;top:230px;width:312px;box-sizing:border-box;padding:24px;border-radius:28px;background:%s;display:flex;flex-direction:column;align-items:center;gap:16px;box-shadow:0 12px 32px rgba(0,0,0,0.5)">'
          '%s<h2 id="dlg-title" style="margin:0;text-align:center;font-size:24px;font-weight:400;line-height:1.3">Unlock now and pay the bill?</h2>'
          '<div style="display:flex;flex-direction:column;gap:10px;font-size:14px;line-height:1.45;color:%s"><p style="margin:0">You\'re playing phone stack and nobody has unlocked yet. If you do, you pick up the bill, and the whole table sees it.</p>'
          '<p style="margin:0">Calls and messages already work without unlocking.</p></div>'
          '<div style="align-self:flex-end;display:flex;gap:8px;margin-top:8px">'
          '<a href="Group.dc.html" style="height:40px;padding:0 12px;border-radius:20px;display:flex;align-items:center;color:%s;text-decoration:none;font-size:14px;font-weight:500">Stay locked</a>'
          '<a href="StackBroken.dc.html" style="height:40px;padding:0 12px;border-radius:20px;display:flex;align-items:center;color:%s;text-decoration:none;font-size:14px;font-weight:500">Unlock and pay</a>'
          '</div></div>') % (S2, icon("alert", 24, BR, 2), MU, CO, CO)
page("StackWarning.dc.html", "Emergency unlock warning", android_status("9:34") + android_bar("Dinner at Maya's", right=icon_btn("moreV", "More options", color=CR)) +
     main_col(bg_tickets, pad="8px 16px 32px") +
     '<div aria-hidden="true" style="position:absolute;inset:0;background:rgba(12,8,6,0.72)"></div>' + dialog, android=True)

# 15 · Chris broke the stack (everyone else)
page("StackBroken.dc.html", "Chris broke the stack", ios_status("9:35") + ios_nav(right=icon_btn("more", "Session details")) + main_col(
    large_title("Dinner at Maya's") +
    headline("Chris broke the stack", "Chris unlocked at 9:34 PM, so Chris pays the bill. Everyone else is still locked.") +
    tickets([GT("112", "Chris", "Samsung", "void", "Unlocked", "9:34 PM", stamp="Pays the bill"),
             GT("108", "Alex (you)", "iPhone", "torn", "Locked"),
             GT("107", "Maya", "Pixel", "torn", "Locked"),
             GT("109", "Dev", "iPhone", "torn", "Locked"),
             GT("110", "Priya", "Galaxy", "torn", "Locked"),
             GT("111", "Sam", "iPhone", "torn", "Locked")], gap=8) +
    spacer() + stack(btn("Hand back my ticket", "tinted", href="Group.dc.html"),
                     caption("Nothing unlocks until Maya, Dev, Priya and Sam hand theirs back too.")),
    pad="0 20px 34px", gap=18))

# 16 · Group recap
g_top = ('<div style="display:flex;flex-direction:column;gap:2px"><span style="font-family:%s;font-weight:800;font-size:30px;line-height:1">Chris pays the bill</span>'
         '<span style="font-size:14px;color:%s">Broke the stack first, at 9:34 PM</span></div>'
         '<div style="display:flex;flex-direction:column">%s%s%s%s</div>') % (
    COND, INK2,
    recap_row("Lasted to the end", "5 of 6"),
    recap_row("Tries to open a locked app", "23"),
    recap_row("Zero tries all night", "Maya"),
    recap_row("Most tries", "Dev, 9", last=True))
g_stub = ('<span style="font-family:%s;font-weight:800;font-size:22px;font-variant-numeric:tabular-nums">No. 107 to 112</span>'
          '<span style="font-size:13px;color:%s">7:20 to 10:01 PM</span>') % (COND, INK2)
page("GroupRecap.dc.html", "Group recap", ios_status("10:02") + main_col(
    '<div style="height:8px"></div>' +
    stack(large_title("Table released"),
          '<p style="margin:0;font-size:17px;line-height:1.45;color:%s">Dinner at Maya\'s · 6 people · 2h 41m with phones down.</p>' % MU, gap=8) +
    vticket(g_top, g_stub, h=318) +
    spacer() + btn("Done", href="Main.dc.html"),
    pad="0 20px 34px", gap=22))

print("ok")
