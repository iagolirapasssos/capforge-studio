"""Draws the pictures of the game examples (original pixel art, made here).

python3 game_art.py <out dir>   writes <out dir>/<GameId>/<name>.png
"""
import os
import sys
from PIL import Image, ImageDraw, ImageFont, ImageFilter

HERE = os.path.dirname(os.path.abspath(__file__))
ICON_FONT = os.path.join(HERE, '..', '..', 'appengine', 'build', 'war', 'static', 'fonts', 'MaterialIcons-Regular.ttf')
ICONS = {'play': 0xe037, 'levels': 0xe9b0, 'help': 0xe887, 'pause': 0xe034, 'home': 0xe88a, 'replay': 0xe042,
         'next': 0xe044, 'left': 0xe5c4, 'right': 0xe5c8, 'up': 0xe5d8, 'lock': 0xe897, 'star': 0xe838,
         'trophy': 0xea65, 'heart': 0xe87d, 'back': 0xe5c4}


def pix(rows, pal, scale=4):
    """Pixel art from strings: one character per pixel, '.' is transparent."""
    h, w = len(rows), max(len(r) for r in rows)
    im = Image.new('RGBA', (w, h), (0, 0, 0, 0))
    px = im.load()
    for y, r in enumerate(rows):
        for x, ch in enumerate(r):
            if ch != '.' and ch != ' ':
                px[x, y] = pal[ch]
    return im.resize((w * scale, h * scale), Image.NEAREST)


def hexc(s, a=255):
    s = s.lstrip('#')
    return (int(s[0:2], 16), int(s[2:4], 16), int(s[4:6], 16), a)


def icon(name, size=96, fg='#ffffff', bg=None, ring=None):
    im = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    if bg:
        d.ellipse((2, 2, size - 3, size - 3), fill=hexc(bg) if isinstance(bg, str) else bg)
    if ring:
        d.ellipse((2, 2, size - 3, size - 3), outline=hexc(ring), width=max(2, size // 24))
    f = ImageFont.truetype(ICON_FONT, int(size * 0.6))
    ch = chr(ICONS[name])
    bb = d.textbbox((0, 0), ch, font=f)
    d.text(((size - (bb[2] - bb[0])) / 2 - bb[0], (size - (bb[3] - bb[1])) / 2 - bb[1]), ch, font=f, fill=hexc(fg))
    return im


def gradient(w, h, top, bottom):
    im = Image.new('RGBA', (w, h))
    d = ImageDraw.Draw(im)
    t, b = hexc(top), hexc(bottom)
    for y in range(h):
        k = y / max(1, h - 1)
        d.line([(0, y), (w, y)], fill=tuple(int(t[i] + (b[i] - t[i]) * k) for i in range(4)))
    return im


def save(im, out, game, name):
    os.makedirs(os.path.join(out, game), exist_ok=True)
    im.save(os.path.join(out, game, name + '.png'), optimize=True)


def ui_icons(out, game, accent):
    for n in ('play', 'levels', 'help', 'pause', 'home', 'replay', 'next', 'lock', 'star', 'trophy', 'heart', 'back'):
        save(icon(n, 96), out, game, 'ic_' + n)
    for n in ('left', 'right', 'up'):
        save(icon(n, 128, bg=(255, 255, 255, 70), ring='#ffffff'), out, game, 'pad_' + n)


def hills(w, h, sky_top, sky_bottom, far, near, clouds=True):
    im = gradient(w, h, sky_top, sky_bottom)
    d = ImageDraw.Draw(im)
    if clouds:
        for cx, cy, r in ((w * .15, h * .18, 28), (w * .55, h * .1, 22), (w * .82, h * .24, 30)):
            for dx, dy, k in ((-1.1, .2, .8), (0, 0, 1), (1.1, .25, .75)):
                rr = r * k
                d.ellipse((cx + dx * r - rr, cy + dy * r - rr, cx + dx * r + rr, cy + dy * r + rr), fill=(255, 255, 255, 230))
    for (col, base, amp, n) in ((far, .62, .14, 3), (near, .78, .1, 5)):
        pts = [(0, h)]
        for i in range(0, w + 1, 8):
            import math
            pts.append((i, h * base - h * amp * (0.5 + 0.5 * math.sin(i / w * math.pi * n))))
        pts.append((w, h))
        d.polygon(pts, fill=hexc(col))
    return im


# ------------------------------------------------------------------ Block Kingdom (side-scrolling platformer)
def block_kingdom(out):
    g = 'BlockKingdom'
    ui_icons(out, g, '#E53935')
    P = {'k': hexc('#1b1b2f'), 't': hexc('#00897b'), 'T': hexc('#004d40'), 's': hexc('#ffe0c2'), 'w': hexc('#ffffff'),
         'o': hexc('#ff9800'), 'O': hexc('#e65100'), 'g': hexc('#546e7a'), 'G': hexc('#37474f'), 'b': hexc('#795548')}
    hero = {
        'hero_idle': ['...t......t.....', '...tt....tt.....', '...tttttttt.....', '..tttttttttt....', '..ttsssssstt....',
                      '..tswkssswkt....', '..tskkssskkt....', '..ttssssssTt....', '...tOooooOT.....', '...oogggggoo....',
                      '...ogggggggo....', '...sgggggggs....', '....gGgGgg......', '....gg..gg......', '...bbb..bbb.....',
                      '................'],
        'hero_walk1': ['...t......t.....', '...tt....tt.....', '...tttttttt.....', '..tttttttttt....', '..ttsssssstt....',
                       '..tswkssswkt....', '..tskkssskkt....', '..ttssssssTt....', '...tOooooOToo...', '...oogggggg.oo..',
                       '..sogggggggs....', '....ggggggg.....', '...gg....gg.....', '..gg......gg....', '.bbb......bbb...',
                       '................'],
        'hero_walk2': ['...t......t.....', '...tt....tt.....', '...tttttttt.....', '..tttttttttt....', '..ttsssssstt....',
                       '..tswkssswkt....', '..tskkssskkt....', '..ttssssssTt....', '...tOooooOT.....', '...oogggggoo....',
                       '...ogggggggo....', '...sgggggggs....', '.....gggg.......', '.....g.gg.......', '....bbbbb.......',
                       '................'],
        'hero_jump': ['...t......t..s..', '...tt....tt.ss..', '...tttttttt.g...', '..tttttttttt g..', '..ttsssssstt.g..',
                      '..tswkssswktg...', '..tskkssskktg...', '..ttssssssTg....', 'oo.tOooooOT.....', '.ooogggggg......',
                      '..sgggggggg.....', '....gggggggg....', '....gg....gg....', '...bbb.....bb...', '..........bb....',
                      '................'],
    }
    for n, rows in hero.items():
        rows = [r.ljust(16, '.') for r in rows]
        save(pix(rows, P, 4), out, g, n)
    S = {'g': hexc('#43a047'), 'G': hexc('#1b5e20'), 'w': hexc('#ffffff'), 'k': hexc('#111111'), 'l': hexc('#81c784')}
    slime = [['................', '................', '................', '................', '.....gggggg.....',
              '...gglllgggg....', '..ggllggggggg...', '..gwwkgggwwkg...', '.ggwwkgggwwkgg..', '.gggggggggggggg.',
              '.ggggGGGGGgggg..', '.gggggggggggggg.', '.GGgggggggggGG..', '..GGGGGGGGGGGG..', '................', '................'],
             ['................', '................', '................', '................', '................',
              '................', '....gggggggg....', '..ggllgggggggg..', '.ggwwkgggwwkggg.', '.ggwwkgggwwkgggg',
              'gggggggggggggggg', 'gggggGGGGGgggggg', 'gggggggggggggggg', 'GGGggggggggggGGG', '.GGGGGGGGGGGGGG.', '................']]
    for i, rows in enumerate(slime):
        save(pix(rows, S, 4), out, g, 'slime%d' % (i + 1))
    T = {'g': hexc('#66bb6a'), 'G': hexc('#2e7d32'), 'd': hexc('#a1662f'), 'D': hexc('#7b4a1e'), 'e': hexc('#c68642'),
         'b': hexc('#d4553c'), 'B': hexc('#8e2f1f'), 'm': hexc('#f3c9a8'), 'y': hexc('#ffca28'), 'Y': hexc('#ff8f00'),
         'w': hexc('#fff8e1'), 'k': hexc('#3e2723'), 'p': hexc('#eceff1'), 's': hexc('#90a4ae'), 'r': hexc('#e53935'),
         'q': hexc('#ffe082')}
    tiles = {
        'tile_grass': ['gggggggggggggggg', 'gGggggGggggGgggg', 'GGgGGGGgGGGGgGGG', 'ddGddddGddddGddd', 'dddddddddddddddd',
                       'ddeddddddDdddedd', 'dddddddddddddddd', 'dddDddddeddddddd', 'dddddddddddddDdd', 'ddeddddddddddddd',
                       'dddddDdddddddedd', 'dddddddddddddddd', 'ddddddddeddDdddd', 'dDdddddddddddddd', 'ddddddedddddddDd',
                       'dddddddddddddddd'],
        'tile_dirt': ['dddddddddddddddd', 'ddeddddddDdddedd', 'dddddddddddddddd', 'dddDddddeddddddd', 'dddddddddddddDdd',
                      'ddeddddddddddddd', 'dddddDdddddddedd', 'dddddddddddddddd', 'ddddddddeddDdddd', 'dDdddddddddddddd',
                      'ddddddedddddddDd', 'dddddddddddddddd', 'ddeddddddDdddedd', 'dddddddddddddddd', 'dddDddddeddddddd',
                      'dddddddddddddddd'],
        'tile_brick': ['bbbbbbbmbbbbbbbm', 'bbbbbbbmbbbbbbbm', 'bbbbbbbmbbbbbbbm', 'BBBBBBBBBBBBBBBB', 'bbbmbbbbbbbmbbbb',
                       'bbbmbbbbbbbmbbbb', 'bbbmbbbbbbbmbbbb', 'BBBBBBBBBBBBBBBB', 'bbbbbbbmbbbbbbbm', 'bbbbbbbmbbbbbbbm',
                       'bbbbbbbmbbbbbbbm', 'BBBBBBBBBBBBBBBB', 'bbbmbbbbbbbmbbbb', 'bbbmbbbbbbbmbbbb', 'bbbmbbbbbbbmbbbb',
                       'BBBBBBBBBBBBBBBB'],
        'tile_stone': ['ssssssssssssssss', 'spppppppsppppppk', 'spssssspspsssssk', 'spssssspspsssssk', 'spssssspspsssssk',
                       'skkkkkkksskkkkkk', 'ssssssssssssssss', 'sppppsppppppsppk', 'spsssspssssspssk', 'spsssspssssspssk',
                       'spsssspssssspssk', 'skkkkkkkkkkkkkkk', 'ssssssssssssssss', 'spppppppsppppppk', 'spssssspspsssssk',
                       'skkkkkkksskkkkkk'],
        'tile_coin': ['................', '.....YYYYYY.....', '....YyyyyyyY....', '...YyywwyyyyY...', '...YywyyyyyyY...',
                      '...YywyyYYyyY...', '...YyyyyYYyyY...', '...YyyyyYYyyY...', '...YyyyyYYyyY...', '...YyyyyYYyyY...',
                      '...YyyyyyyyyY...', '...YyyyyyyyyY...', '....YyyyyyyY....', '.....YYYYYY.....', '................',
                      '................'],
        'tile_flag': ['.ss.............', '.sprrrrrrr......', '.sprrrrrrrrr....', '.sprrrwwrrrrrr..', '.sprrwwwwrrrrrr.',
                      '.sprrrwwrrrrr...', '.sprrrrrrrr.....', '.sprrrr.........', '.sp.............', '.sp.............',
                      '.sp.............', '.sp.............', '.sp.............', '.sp.............', 'ssss............',
                      'ssss............'],
        'tile_spike': ['................', '................', '................', '................', '................',
                       '................', '...p.......p....', '...p.......p....', '..psp.....psp...', '..psp.....psp...',
                       '.pssp....pssp...', '.psssp..psssp...', 'psssssppssssssp.', 'pssssssssssssssp', 'ssssssssssssssss',
                       'ssssssssssssssss'],
    }
    for n, rows in tiles.items():
        save(pix(rows, T, 4), out, g, n)
    save(hills(480, 270, '#64b5f6', '#e3f2fd', '#a5d6a7', '#66bb6a'), out, g, 'bg_game')
    menu = hills(540, 960, '#1e88e5', '#bbdefb', '#81c784', '#43a047')
    menu.alpha_composite(pix(hero['hero_jump'], P, 12), (170, 520))
    save(menu, out, g, 'bg_menu')


# ------------------------------------------------------------------ Sky Tower (climbing platformer)
def sky_tower(out):
    g = 'SkyTower'
    ui_icons(out, g, '#7E57C2')
    P = {'g': hexc('#26c6da'), 'G': hexc('#00838f'), 'w': hexc('#ffffff'), 'k': hexc('#102027'), 'p': hexc('#f48fb1'),
         'y': hexc('#ffee58')}
    frog = {'hopper_idle': ['................', '................', '...ww.....ww....', '..wkkw...wkkw...', '..wkkwggggkkw...',
                            '...wwggggggww...', '..gggggggggggg..', '.gggpggggggpggg.', '.gggggggggggggg.', '.ggGkkkkkkkkGgg.',
                            '.gggGGGGGGGGggg.', '..gggggggggggg..', '..ggg.gggg.ggg..', '.GGGG......GGGG.', '................',
                            '................'],
            'hopper_jump': ['...ww.....ww....', '..wkkw...wkkw...', '..wkkwggggkkw...', '...wwggggggww...', '..gggggggggggg..',
                            '.gggpggggggpggg.', '.gggggggggggggg.', '.ggGkkkkkkkkGgg.', '.gggGGGGGGGGggg.', '..gggggggggggg..',
                            '...gg.gggg.gg...', '..gg........gg..', '.gg..........gg.', '.G............G.', '................',
                            '................']}
    for n, rows in frog.items():
        save(pix(rows, P, 4), out, g, n)
    T = {'c': hexc('#eceff1'), 'C': hexc('#b0bec5'), 'w': hexc('#ffffff'), 'v': hexc('#7e57c2'), 'V': hexc('#4527a0'),
         'y': hexc('#ffd740'), 'Y': hexc('#ff9100'), 'r': hexc('#ff5252'), 'R': hexc('#c62828'), 's': hexc('#b0bec5'),
         'p': hexc('#e0e0e0')}
    tiles = {
        'tile_cloud': ['................', '...wwww...www...', '.wwwwwwwwwwwwww.', 'wwwwwwwwwwwwwwww', 'wcwwcwwwcwwwcwww',
                       'cccccccccccccccc', 'cCccCcccCcccCccc', 'CCCCCCCCCCCCCCCC', '................', '................',
                       '................', '................', '................', '................', '................',
                       '................'],
        'tile_wall': ['vvvvvvvVvvvvvvvV', 'vvvvvvvVvvvvvvvV', 'VVVVVVVVVVVVVVVV', 'vvvVvvvvvvvVvvvv', 'vvvVvvvvvvvVvvvv',
                      'VVVVVVVVVVVVVVVV', 'vvvvvvvVvvvvvvvV', 'vvvvvvvVvvvvvvvV', 'VVVVVVVVVVVVVVVV', 'vvvVvvvvvvvVvvvv',
                      'vvvVvvvvvvvVvvvv', 'VVVVVVVVVVVVVVVV', 'vvvvvvvVvvvvvvvV', 'vvvvvvvVvvvvvvvV', 'VVVVVVVVVVVVVVVV',
                      'vvvVvvvvvvvVvvvv'],
        'tile_star': ['................', '.......Y........', '.......YY.......', '......YyyY......', '......YyyY......',
                      'YYYYYYYyyYYYYYY.', '.YyyyyyywyyyyY..', '..YyyyyywyyyY...', '...YyyyyyyyY....', '...YyyyyyyyY....',
                      '..YyyyYYYyyyY...', '..YyyY...YyyY...', '.YyY.......YyY..', '.YY.........YY..', '................',
                      '................'],
        'tile_goal': ['......yy........', '.....yYYy.......', '....yYrrYy......', '...yYrrrrYy.....', '..yYrrwwrrYy....',
                      '..yYrrwwrrYy....', '...yYrrrrYy.....', '....yYrrYy......', '.....yYYy.......', '......yy........',
                      '......ss........', '......ss........', '......ss........', '.....ssss.......', '....ssssss......',
                      '...pppppppp.....'],
        'tile_spike': ['................', '................', '................', '................', '................',
                       '................', '...p.......p....', '...p.......p....', '..prp.....prp...', '..prp.....prp...',
                       '.prrp....prrp...', '.prrrp..prrrp...', 'prrrrrpprrrrrrp.', 'pRRRRRRRRRRRRRRp', 'RRRRRRRRRRRRRRRR',
                       'RRRRRRRRRRRRRRRR'],
    }
    for n, rows in tiles.items():
        save(pix(rows, T, 4), out, g, n)
    bg = gradient(270, 480, '#1a237e', '#7e57c2')
    d = ImageDraw.Draw(bg)
    import random
    rnd = random.Random(7)
    for _ in range(70):
        x, y = rnd.randrange(270), rnd.randrange(480)
        d.point((x, y), fill=(255, 255, 255, rnd.randrange(120, 255)))
    save(bg, out, g, 'bg_game')
    menu = gradient(540, 960, '#1a237e', '#ba68c8')
    d = ImageDraw.Draw(menu)
    for _ in range(140):
        x, y = rnd.randrange(540), rnd.randrange(700)
        r = rnd.choice((1, 1, 2))
        d.ellipse((x - r, y - r, x + r, y + r), fill=(255, 255, 255, rnd.randrange(130, 255)))
    for i in range(6):
        menu.alpha_composite(pix(tiles['tile_cloud'], T, 5), (40 + (i % 2) * 300, 860 - i * 150))
    menu.alpha_composite(pix(frog['hopper_jump'], P, 10), (190, 360))
    save(menu, out, g, 'bg_menu')


# ------------------------------------------------------------------ Turbo Lanes (top-down racing)
def turbo_lanes(out):
    g = 'TurboLanes'
    ui_icons(out, g, '#FF6D00')
    def car(body, dark):
        P = {'b': hexc(body), 'B': hexc(dark), 'k': hexc('#212121'), 'w': hexc('#b3e5fc'), 'y': hexc('#fff59d'),
             'r': hexc('#ff1744'), 'W': hexc('#ffffff')}
        return pix(['....yBBBBy....', '...BbbbbbbB...', '..kBbbWbbbBk..', '..kBbbWbbbBk..', '...BwwwwwwB...',
                    '...BwwwwwwB...', '...BbbbbbbB...', '...BbbbbbbB...', '...BbbWbbbB...', '...BbbWbbbB...',
                    '...BbbbbbbB...', '...BwwwwwwB...', '..kBbbbbbbBk..', '..kBbbbbbbBk..', '...BbbbbbbB...',
                    '....rBBBBr....'], P, 4)
    save(car('#ff6d00', '#bf360c'), out, g, 'car_player')
    for i, (c, d) in enumerate((('#2979ff', '#0d47a1'), ('#00c853', '#1b5e20'), ('#d500f9', '#6a1b9a'), ('#ffd600', '#f57f17'))):
        im = car(c, d).rotate(180)
        save(im, out, g, 'car_%d' % (i + 1))
    T = {'a': hexc('#455a64'), 'A': hexc('#37474f'), 'w': hexc('#ffffff'), 'g': hexc('#43a047'), 'G': hexc('#2e7d32'),
         'y': hexc('#ffd600'), 'k': hexc('#111111'), 'o': hexc('#263238'), 'O': hexc('#000000'), 'c': hexc('#00e5ff'),
         'C': hexc('#0091ea'), 'r': hexc('#ff1744')}
    tiles = {
        'tile_road': ['aaaaaaaaaaaaaaaa'] * 4 + ['aaaaaaaAaaaaaaaa'] + ['aaaaaaaaaaaaaaaa'] * 6 + ['aaaAaaaaaaaaaaaa'] + ['aaaaaaaaaaaaaaaa'] * 4,
        'tile_line': ['aaaaaaawwaaaaaaa'] * 6 + ['aaaaaaaaaaaaaaaa'] * 4 + ['aaaaaaawwaaaaaaa'] * 6,
        'tile_grass': ['gggggGggggggggGg', 'ggggggggggGggggg', 'gGgggggggggggggg', 'ggggggGggggggGgg'] * 4,
        'tile_edge_l': ['ggggggggggwwraaa', 'ggggggggggwwraaa', 'ggggggggggwwwaaa', 'ggggggggggwwwaaa'] * 4,
        'tile_edge_r': ['aaarwwgggggggggg', 'aaarwwgggggggggg', 'aaawwwgggggggggg', 'aaawwwgggggggggg'] * 4,
        'tile_finish': ['wwkkwwkkwwkkwwkk', 'wwkkwwkkwwkkwwkk', 'kkwwkkwwkkwwkkww', 'kkwwkkwwkkwwkkww'] * 4,
        'tile_oil': ['aaaaaaaaaaaaaaaa', 'aaaaaooooaaaaaaa', 'aaaoooOOooooaaaa', 'aaooOOOOOOoooaaa', 'aaoOOOOOOOOOooaa',
                     'aoOOOcOOOOOOOoaa', 'aoOOOOOOOOOOOoaa', 'aaoOOOOOOOOOooaa', 'aaaooOOOOOOooaaa', 'aaaaoooOOoooaaaa',
                     'aaaaaaooooaaaaaa', 'aaaaaaaaaaaaaaaa', 'aaaaaaaaaaaaaaaa', 'aaaaaaaaaaaaaaaa', 'aaaaaaaaaaaaaaaa',
                     'aaaaaaaaaaaaaaaa'],
        'tile_boost': ['aaaaaaaaaaaaaaaa', 'aaaaaaacCaaaaaaa', 'aaaaaaccCCaaaaaa', 'aaaaacccCCCaaaaa', 'aaaacccaaCCCaaaa',
                       'aaaccaaaaaaCCaaa', 'aaaaaaacCaaaaaaa', 'aaaaaaccCCaaaaaa', 'aaaaacccCCCaaaaa', 'aaaacccaaCCCaaaa',
                       'aaaccaaaaaaCCaaa', 'aaaaaaaaaaaaaaaa', 'aaaaaaaaaaaaaaaa', 'aaaaaaaaaaaaaaaa', 'aaaaaaaaaaaaaaaa',
                       'aaaaaaaaaaaaaaaa'],
    }
    for n, rows in tiles.items():
        save(pix(rows, T, 4), out, g, n)
    menu = gradient(540, 960, '#ff6d00', '#311b92')
    d = ImageDraw.Draw(menu)
    d.polygon([(200, 960), (340, 960), (290, 430), (250, 430)], fill=(55, 71, 79, 255))
    for y in range(450, 960, 60):
        k = (y - 430) / 530
        d.rectangle((268 - 3 * k, y, 272 + 3 * k, y + 25 * k), fill=(255, 255, 255, 255))
    menu.alpha_composite(car('#ff6d00', '#bf360c').resize((112, 128), Image.NEAREST), (214, 760))
    save(menu, out, g, 'bg_menu')


# ------------------------------------------------------------------ Castle Catapult (launch physics)
def castle_catapult(out):
    g = 'CastleCatapult'
    ui_icons(out, g, '#6D4C41')
    P = {'s': hexc('#9e9e9e'), 'S': hexc('#616161'), 'w': hexc('#e0e0e0'), 'k': hexc('#212121')}
    save(pix(['....SSSS....', '..SsssssS...', '.SswwssssS..', '.SswsssssS..', 'SsssssssssS.', 'SssssssssSS.',
              'SsssssssssS.', 'SSsssssssSS.', '.SSssssssS..', '.SSSsssSSS..', '..SSSSSSS...', '....SSSS....'], P, 4),
         out, g, 'stone')
    W = {'w': hexc('#a1662f'), 'W': hexc('#6d4c41'), 'l': hexc('#c68642'), 'n': hexc('#3e2723')}
    save(pix(['WWWWWWWWWWWW', 'WlllllllllnW', 'WlWllllllWnW', 'WllWllllWlnW', 'WlllWllWllnW', 'WllllWWlllnW',
              'WllllWWlllnW', 'WlllWllWllnW', 'WllWllllWlnW', 'WlWllllllWnW', 'WnnnnnnnnnnW', 'WWWWWWWWWWWW'], W, 4),
         out, g, 'crate')
    save(pix(['WWWWWWWWWWWWWWWWWWWWWWWW', 'WllllllnllllllllnlllllnW', 'WlllllllllllnlllllllllnW',
              'WnnnnnnnnnnnnnnnnnnnnnnW', 'WWWWWWWWWWWWWWWWWWWWWWWW'], W, 4), out, g, 'plank')
    M = {'g': hexc('#7cb342'), 'G': hexc('#33691e'), 'w': hexc('#ffffff'), 'k': hexc('#1b1b1b'), 'r': hexc('#e53935'),
         'y': hexc('#fdd835')}
    save(pix(['...y..y..y...', '...yyyyyyy...', '....ggggg....', '..ggggggggg..', '.ggwwgggwwgg.', '.ggwkgggwkgg.',
              'ggggggggggggg', 'ggggrrrrrgggg', 'gggggrrrggggg', '.ggggggggggg.', '..GGGGGGGGG..', '...GGGGGGG...'], M, 4),
         out, g, 'grump')
    save(pix(['...y..y..y...', '...yyyyyyy...', '....ggggg....', '..ggggggggg..', '.ggkkgggkkgg.', '.ggwkgggkwgg.',
              'ggggggggggggg', 'gggggkkkggggg', 'ggggkgggkgggg', '.ggggggggggg.', '..GGGGGGGGG..', '...GGGGGGG...'], M, 4),
         out, g, 'grump_hit')
    S = {'w': hexc('#8d6e63'), 'W': hexc('#4e342e'), 'r': hexc('#3e2723')}
    save(pix(['W.........W', 'Ww.......wW', 'Ww.......wW', '.Ww.....wW.', '..Ww...wW..', '...WwwwW...', '....WwW....',
              '....WwW....', '....WwW....', '....WwW....', '....WwW....', '....WwW....', '...WWWWW...', '..WWWWWWW..'], S, 5),
         out, g, 'sling')
    Gd = {'g': hexc('#7cb342'), 'G': hexc('#558b2f'), 'd': hexc('#8d6e63'), 'D': hexc('#6d4c41')}
    save(pix(['gggggggggggggggg', 'gGgggGgggGgggGgg', 'GdGGdGGGdGGGdGGd', 'dddddddddddddddd', 'ddDdddddDddddddd',
              'dddddddddddddDdd', 'dDddddDddddddddd', 'dddddddddddddddd'], Gd, 4), out, g, 'ground')
    save(hills(480, 270, '#ffb74d', '#fff3e0', '#bcaaa4', '#8d6e63', clouds=True), out, g, 'bg_game')
    menu = hills(540, 960, '#ff7043', '#ffe0b2', '#a1887f', '#6d4c41')
    save(menu, out, g, 'bg_menu')


# ------------------------------------------------------------------ Buzzy Flight (tap to fly)
def buzzy_flight(out):
    g = 'BuzzyFlight'
    ui_icons(out, g, '#F9A825')
    B = {'y': hexc('#ffd54f'), 'Y': hexc('#f9a825'), 'k': hexc('#212121'), 'w': hexc('#e1f5fe'), 'W': hexc('#81d4fa'),
         'p': hexc('#f48fb1')}
    bee = {'bee1': ['................', '.....wwww.......', '....wWWWWw......', '....wWWWWw......', '.....wwww.......',
                    '...yykkyykkyy...', '..yyykkyykkyyk..', '.yykyykkyykkyyk.', '.yyyyykkyykkyy..', '..pyyykkyykkyk..',
                    '...yyykkyykky...', '....yykkyykk....', '................', '................', '................',
                    '................'],
           'bee2': ['................', '................', '................', '................', '................',
                    '...yykkyykkyy...', '..yyykkyykkyyk..', '.yykyykkyykkyyk.', '.yyyyykkyykkyy..', '..pyyykkyykkyk..',
                    '...yyykkyykky...', '....wwwwkk......', '...wWWWWw.......', '...wWWWWw.......', '....wwww........',
                    '................']}
    for n, rows in bee.items():
        save(pix(rows, B, 4), out, g, n)
    F = {'g': hexc('#43a047'), 'G': hexc('#1b5e20'), 'l': hexc('#81c784')}
    stem = Image.new('RGBA', (64, 640), (0, 0, 0, 0))
    d = ImageDraw.Draw(stem)
    d.rectangle((14, 0, 50, 640), fill=hexc('#43a047'))
    d.rectangle((14, 0, 22, 640), fill=hexc('#81c784'))
    d.rectangle((44, 0, 50, 640), fill=hexc('#1b5e20'))
    for y in range(40, 640, 90):
        d.ellipse((44, y, 64, y + 20), fill=hexc('#66bb6a'))
        d.ellipse((0, y + 45, 20, y + 65), fill=hexc('#66bb6a'))
    top = stem.copy()
    dt = ImageDraw.Draw(top)
    for k in range(8):
        a = k * 45
        import math
        cx, cy = 32 + 22 * math.cos(math.radians(a)), 616 + 22 * math.sin(math.radians(a))
        dt.ellipse((cx - 14, cy - 14, cx + 14, cy + 14), fill=hexc('#ec407a'))
    dt.ellipse((18, 602, 46, 630), fill=hexc('#ffee58'))
    save(top, out, g, 'stem_top')
    bot = stem.copy()
    db = ImageDraw.Draw(bot)
    for k in range(8):
        a = k * 45
        cx, cy = 32 + 22 * math.cos(math.radians(a)), 24 + 22 * math.sin(math.radians(a))
        db.ellipse((cx - 14, cy - 14, cx + 14, cy + 14), fill=hexc('#ab47bc'))
    db.ellipse((18, 10, 46, 38), fill=hexc('#ffee58'))
    save(bot, out, g, 'stem_bottom')
    save(hills(270, 480, '#4fc3f7', '#e1f5fe', '#aed581', '#7cb342'), out, g, 'bg_game')
    menu = hills(540, 960, '#29b6f6', '#fff9c4', '#c5e1a5', '#8bc34a')
    menu.alpha_composite(pix(bee['bee1'], B, 14), (158, 330))
    save(menu, out, g, 'bg_menu')


if __name__ == '__main__':
    out = sys.argv[1]
    for f in (block_kingdom, sky_tower, turbo_lanes, castle_catapult, buzzy_flight):
        f(out)
    print('ok')
