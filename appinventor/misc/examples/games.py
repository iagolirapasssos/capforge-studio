# Complete game examples: each one has a menu (Screen1), a level picker (Levels) and the game
# (Game), runs full screen and uses pictures drawn by game_art.py. All characters and art are
# original.
from dsl import *
import examples

H = 'HorizontalArrangement'
V = 'VerticalArrangement'
FILL = '-2'
WHITE = '&HFFFFFFFF'
FULL = dict(TitleVisible='False', ShowStatusBar='False', Sizing='Responsive')
UI_ICONS = ['ic_%s.png' % n for n in ('play', 'levels', 'help', 'pause', 'home', 'replay', 'next', 'lock', 'star',
                                      'trophy', 'heart', 'back')]
LEVELS = 3
TDB = ('TinyDB', 'TinyDB1')


APP_PROPS = ('AppName', 'Sizing', 'Theme', 'ShowListsAsJson', 'AccentColor', 'PrimaryColor', 'PrimaryColorDark')


def sub_screen(scm):
    # Project-wide settings live on Screen1 only.
    for k in APP_PROPS:
        scm['Properties'].pop(k, None)
    return scm


def game(id_, icon, screens, assets):
    name, comps, blocks, form = screens[0]
    examples.EX.append({
        'id': id_, 'cat': 'games', 'icon': icon,
        'scm': screen(id_, comps, **form), 'bky': bky(*blocks, key=id_),
        'screens': [{'name': n, 'scm': sub_screen(screen(id_, c, name=n, **f)), 'bky': bky(*b, key=id_ + '.' + n)}
                    for n, c, b, f in screens[1:]],
        'assets': assets})


def big_button(name, key, color, **kw):
    p = dict(Text='{{%s}}' % key, Width='-1070', Height='56', FontSize='20', FontBold='True', TextColor=WHITE,
             BackgroundColor=color, CornerRadius='28', Elevation='4', Shape='1')
    p.update(kw)
    return C('Button', name, **p)


def icon_button(name, image, size='48', **kw):
    p = dict(Image=image, Width=size, Height=size, Text='')
    p.update(kw)
    return C('Button', name, **p)


def white_label(name, text_, size='16', **kw):
    p = dict(Text=text_, FontSize=size, TextColor=WHITE, TextAlignment='1')
    p.update(kw)
    return C('Label', name, **p)


def sfx(name):
    return call('Sound', name, 'Play')


def audio(music, effects):
    """Looping game music and one Sound per effect: effects maps component name to wav file."""
    out = [C('Player', 'Music', Source=music, Loop='True', PlayOnlyInForeground='True', Volume='55')]
    for name, (src, gap) in effects.items():
        out.append(C('Sound', name, Source=src, MinimumInterval=str(gap)))
    return out


def scenery(canvas, layers):
    """ParallaxLayer components for a canvas: (name, picture, scroll factor, extra properties)."""
    out = []
    for name, pic, factor, extra in layers:
        p = dict(Canvas=canvas, Picture=pic, ScrollFactor=str(factor))
        p.update(extra)
        out.append(C('ParallaxLayer', name, **p))
    return out


SIDE_SCENERY = [('FarClouds', 'para_clouds.png', 0.05, dict(DriftSpeed='-10')),
                ('Mountains', 'para_mountains.png', 0.15, {}),
                ('Hills', 'para_hills.png', 0.4, {})]
BASE_SFX = {'SfxWin': ('sfx_win.wav', 300), 'SfxLose': ('sfx_lose.wav', 300)}
AUDIO_FILES = ['music_menu.wav', 'music_game.wav', 'sfx_win.wav', 'sfx_lose.wav']


def tdb_get(tag, default):
    return call(*TDB, 'GetValue', text(tag), default)


# ------------------------------------------------------------------ menu and level picker
def menu_screen(gid, accent, accent2, orientation):
    best = set_('Label', 'BestLabel', 'Text', join(T('g.best'), text(': '), tdb_get('best', num(0))))
    comps = [C(V, 'MenuBox',
               white_label('TitleLabel', '{{%s.t}}' % gid, '40', FontBold='True', Width=FILL),
               white_label('TagLabel', '{{%s.d}}' % gid, '16', Width='-1085'),
               C('Label', 'Gap1', Height='28', Text=''),
               big_button('PlayButton', 'g.play', accent),
               C('Label', 'Gap2', Height='12', Text=''),
               big_button('LevelsButton', 'g.levels', accent2),
               C('Label', 'Gap3', Height='12', Text=''),
               big_button('HowButton', 'g.howto', '&HCC263238'),
               C('Label', 'Gap4', Height='20', Text=''),
               white_label('BestLabel', '', '18', FontBold='True'),
               Width=FILL, Height=FILL, AlignHorizontal='3', AlignVertical='2'),
             C('Notifier', 'Notifier1'), C('TinyDB', 'TinyDB1', Namespace=gid),
             C('Player', 'MenuMusic', Source='music_menu.wav', Loop='True', PlayOnlyInForeground='True',
               Volume='45')]
    music = call('Player', 'MenuMusic', 'Start')
    blocks = [event('Form', 'Screen1', 'Initialize', best, music),
              event('Form', 'Screen1', 'OtherScreenClosed', best, music),
              event('Button', 'PlayButton', 'Click', open_screen('Game', tdb_get('unlocked', num(1)))),
              event('Button', 'LevelsButton', 'Click', open_screen('Levels')),
              event('Button', 'HowButton', 'Click',
                    call('Notifier', 'Notifier1', 'ShowMessageDialog', T(gid + '.how'), T('g.howto'), T('g.ok')))]
    form = dict(FULL, BackgroundImage='bg_menu.png', ScreenOrientation=orientation, AlignHorizontal='3',
                AlignVertical='2')
    return ('Screen1', comps, blocks, form)


def levels_screen(gid, accent, orientation):
    buttons = [C('Button', 'Level%d' % i, Text=str(i), Width='84', Height='84', FontSize='30', FontBold='True',
                 TextColor=WHITE, BackgroundColor=accent, CornerRadius='24', Elevation='4', Shape='1')
               for i in range(1, LEVELS + 1)]
    row = []
    for i, b in enumerate(buttons):
        if i:
            row.append(C('Label', 'Space%d' % i, Width='16', Text=''))
        row.append(b)
    comps = [C(V, 'LevelBox',
               white_label('TitleLabel', '{{g.levels}}', '34', FontBold='True', Width=FILL),
               white_label('HintLabel', '{{g.pick}}', '16', Width=FILL),
               C('Label', 'Gap1', Height='24', Text=''),
               C(H, 'LevelRow', *row, AlignHorizontal='3', Width=FILL),
               C('Label', 'Gap2', Height='28', Text=''),
               big_button('BackButton', 'g.back', '&HCC263238', Width='-1060'),
               Width=FILL, Height=FILL, AlignHorizontal='3', AlignVertical='2'),
             C('TinyDB', 'TinyDB1', Namespace=gid)]
    lb = lambda: list_select(gget('buttons'), lget('i'))
    unlocked = lambda: tdb_get('unlocked', num(1))
    open_ = cmp('LTE', lget('i'), unlocked())
    blocks = [gdecl('buttons', make_list(*[comp('Button', 'Level%d' % i) for i in range(1, LEVELS + 1)])),
              proc('refresh', [],
                   for_range('i', num(1), num(LEVELS),
                             set_any('Button', 'Enabled', lb(), open_),
                             set_any('Button', 'Text', lb(), choose(open_, lget('i'), text(''))),
                             set_any('Button', 'Image', lb(), choose(open_, text(''), text('ic_lock.png'))),
                             set_any('Button', 'BackgroundColor', lb(),
                                     choose(open_, color_num(int(accent[2:], 16)), color_num(0xFF546E7A))))),
              event('Form', 'Levels', 'Initialize', pcall('refresh')),
              event('Form', 'Levels', 'OtherScreenClosed', pcall('refresh')),
              event('Button', 'BackButton', 'Click', close_screen())]
    for i in range(1, LEVELS + 1):
        blocks.append(event('Button', 'Level%d' % i, 'Click', open_screen('Game', num(i))))
    form = dict(FULL, BackgroundImage='bg_menu.png', ScreenOrientation=orientation, AlignHorizontal='3',
                AlignVertical='2')
    return ('Levels', comps, blocks, form)


# ------------------------------------------------------------------ parts shared by the game screens
def hud(extra=()):
    lab = lambda n: white_label(n, '', '16', FontBold='True')
    return C(H, 'Hud', C('Label', 'HudPad', Width='12', Text=''), lab('ScoreLabel'),
             C('Label', 'HudGap1', Width=FILL, Text=''), lab('LevelLabel'),
             C('Label', 'HudGap2', Width=FILL, Text=''), lab('LivesLabel'), *extra,
             icon_button('PauseButton', 'ic_pause.png', '44'),
             Width=FILL, Height='52', BackgroundColor='&H88000000', AlignVertical='2')


def panel():
    return C(V, 'Panel',
             white_label('PanelTitle', '', '34', FontBold='True', Width=FILL),
             white_label('PanelInfo', '', '18', Width=FILL),
             C('Label', 'PanelGap', Height='20', Text=''),
             big_button('ResumeButton', 'g.resume', '&HFF43A047', Width='-1060'),
             big_button('NextButton', 'g.next', '&HFF43A047', Width='-1060'),
             big_button('RetryButton', 'g.restart', '&HFFFB8C00', Width='-1060'),
             big_button('MenuButton', 'g.menu', '&HFF546E7A', Width='-1060'),
             Visible='False', Width=FILL, Height=FILL, AlignHorizontal='3', AlignVertical='2',
             BackgroundColor='&HE61B1B2F')


def hud_update(lives=True, extra=None):
    out = [set_('Label', 'ScoreLabel', 'Text', join(T('g.score'), text(' '), gget('score'))),
           set_('Label', 'LevelLabel', 'Text', join(T('g.level'), text(' '), gget('level')))]
    if lives:
        out.append(set_('Label', 'LivesLabel', 'Text', join(T('g.lives'), text(' '), gget('lives'))))
    elif extra is not None:
        out.append(set_('Label', 'LivesLabel', 'Text', extra))
    return proc('updateHud', [], *out)


def game_common(physics=True, clock='Frame'):
    """Globals, panel, pause, win and lose for a game screen whose level starts in startLevel."""
    def run(on):
        out = [set_('Clock', clock, 'TimerEnabled', true() if on else false())]
        if physics:
            out.append(set_('PhysicsWorld', 'Physics', 'Enabled', true() if on else false()))
        return out
    show = lambda key: set_('Label', 'PanelTitle', 'Text', T(key))
    kind = lambda k: eq(lget('kind'), text(k))
    return [
        gdecl('level', num(1)), gdecl('score', num(0)), gdecl('lives', num(3)), gdecl('playing', false()),
        proc('showPanel', ['kind'],
             gset('playing', false()), *run(False), call('Player', 'Music', 'Pause'),
             set_(V, 'Panel', 'Visible', true()), set_(V, 'GameArea', 'Visible', false()),
             elif_((kind('pause'), [show('g.pause')]), (kind('win'), [show('g.win')]), (kind('lose'), [show('g.lose')]),
                   els=[show('g.alldone')]),
             set_('Label', 'PanelInfo', 'Text', join(T('g.score'), text(' '), gget('score'))),
             set_('Button', 'ResumeButton', 'Visible', kind('pause')),
             set_('Button', 'NextButton', 'Visible', kind('win'))),
        proc('hidePanel', [],
             set_(V, 'Panel', 'Visible', false()), set_(V, 'GameArea', 'Visible', true()),
             gset('playing', true()), *run(True), call('Player', 'Music', 'Start')),
        proc('saveBest', [],
             if_(cmp('GT', gget('score'), tdb_get('best', num(0))),
                 call(*TDB, 'StoreValue', text('best'), gget('score')))),
        proc('winLevel', [],
             sfx('SfxWin'), pcall('saveBest'),
             if_(cmp('LT', gget('level'), num(LEVELS)),
                 [if_(cmp('GT', add(gget('level'), num(1)), tdb_get('unlocked', num(1))),
                      call(*TDB, 'StoreValue', text('unlocked'), add(gget('level'), num(1)))),
                  pcall('showPanel', text('win'), params=['kind'])],
                 pcall('showPanel', text('done'), params=['kind']))),
        proc('loseGame', [], sfx('SfxLose'), pcall('saveBest'), pcall('showPanel', text('lose'), params=['kind'])),
        event('Form', 'Game', 'Initialize',
              if_(is_empty(start_value()), gset('level', num(1)), gset('level', start_value())),
              pcall('startLevel')),
        event('Form', 'Game', 'BackPressed',
              if_(gget('playing'), pcall('showPanel', text('pause'), params=['kind']), close_screen())),
        event('Button', 'PauseButton', 'Click', pcall('showPanel', text('pause'), params=['kind'])),
        event('Button', 'ResumeButton', 'Click', pcall('hidePanel')),
        event('Button', 'NextButton', 'Click', gset('level', add(gget('level'), num(1))), pcall('startLevel')),
        event('Button', 'RetryButton', 'Click', pcall('startLevel')),
        event('Button', 'MenuButton', 'Click', close_screen()),
    ]


def level_map(width, gaps=(), items=(), rows=10, ground=('#', 'd')):
    """A level as rows joined by '/': ground at the bottom with gaps, then items placed at (column, row)."""
    g = [['.'] * width for _ in range(rows)]
    for r, ch in zip(range(rows - len(ground), rows), ground):
        for x in range(width):
            g[r][x] = ch
    for a, b in gaps:
        for r in range(rows - len(ground), rows):
            for x in range(a, b + 1):
                g[r][x] = '.'
    for col, row, s in items:
        for i, ch in enumerate(s):
            if ch != ' ':
                g[row][col + i] = ch
    return '/'.join(''.join(r) for r in g)


# ------------------------------------------------------------------ 1. Block Kingdom: side-scrolling platformer
def block_kingdom():
    gid = 'BlockKingdom'
    maps = [
        level_map(70, [(24, 26)], [
            (2, 6, 'P'), (13, 4, 'BBBBB'), (14, 3, 'ooo'), (27, 5, 'BBBB'), (28, 4, 'oo'), (37, 4, 'BBBBB'),
            (38, 3, 'ooo'), (15, 7, 'E'), (20, 7, '^^'), (33, 7, 'E'), (42, 7, 'BBBB'), (42, 6, 'oooo'),
            (50, 7, 'E'), (54, 7, 'SSSSS'), (55, 6, 'SSSS'), (56, 5, 'SSS'), (57, 4, 'o'), (65, 7, 'F')]),
        level_map(90, [(18, 20), (40, 43), (66, 68)], [
            (2, 6, 'P'), (9, 5, 'BBB'), (10, 4, 'o'), (17, 4, 'ooo'), (22, 7, 'E'), (27, 7, '^^^'), (31, 5, 'BBBBBB'),
            (32, 4, 'oooo'), (36, 7, 'E'), (41, 4, 'oo'), (45, 7, 'SS'), (46, 6, 'S'), (50, 4, 'BBBB'), (51, 3, 'oo'),
            (55, 7, '^^'), (59, 7, 'E'), (62, 6, 'SSS'), (62, 7, 'SSS'), (67, 4, 'ooo'), (71, 7, '^'),
            (74, 7, 'SSSSSS'), (75, 6, 'SSSSS'), (76, 5, 'SSSS'), (77, 4, 'SSS'), (84, 7, 'F')]),
        level_map(110, [(14, 17), (30, 36), (52, 55), (70, 78)], [
            (2, 6, 'P'), (8, 5, 'BBBB'), (9, 4, 'ooo'), (15, 4, 'oo'), (22, 7, 'E'), (25, 7, '^^'), (31, 5, 'BB'),
            (34, 4, 'BB'), (32, 3, 'ooo'), (40, 7, 'E'), (44, 7, '^^^'), (48, 5, 'BBBB'), (49, 4, 'oo'),
            (53, 4, 'oo'), (58, 7, 'E'), (62, 6, 'SS'), (62, 7, 'SS'), (65, 7, '^^'), (71, 5, 'BB'), (74, 4, 'BB'),
            (77, 5, 'BB'), (72, 3, 'o'), (75, 2, 'o'), (78, 3, 'o'), (84, 7, '^^'), (88, 7, 'SSSSSSS'),
            (89, 6, 'SSSSSS'), (90, 5, 'SSSSS'), (91, 4, 'SSSS'), (92, 3, 'ooo'), (103, 7, 'F')]),
    ]
    PW = ('PhysicsWorld', 'Physics')
    HERO = comp('ImageSprite', 'Hero')
    slimes = [C('ImageSprite', 'Slime%d' % i, Picture='slime1.png', Costumes='slime1.png,slime2.png',
                CostumesPlaying='True', CostumeInterval='260', Width='34', Height='30', Visible='False', Z='2')
              for i in (1, 2, 3)]
    game_comps = [
        hud(),
        C(V, 'GameArea',
          C('Canvas', 'GameCanvas',
            C('ImageSprite', 'Hero', Picture='hero_idle.png', Width='32', Height='32', Z='3'), *slimes,
            Width=FILL, Height=FILL, BackgroundImage='bg_sky.png', BackgroundColor='&HFF64B5F6'),
          C(H, 'Controls',
            icon_button('LeftButton', 'pad_left.png', '64'), C('Label', 'PadGap0', Width='12', Text=''),
            icon_button('RightButton', 'pad_right.png', '64'), C('Label', 'PadGap', Width=FILL, Text=''),
            icon_button('JumpButton', 'pad_up.png', '64'),
            Width=FILL, BackgroundColor='&HFF2E7D32', AlignVertical='2'),
          Width=FILL, Height=FILL),
        panel(),
        C('TileMap', 'Level', Canvas='GameCanvas', TileSize='32',
          Tiles='#=tile_grass.png; d=tile_dirt.png; B=tile_brick.png; S=tile_stone.png; o=tile_coin.png; '
                'F=tile_flag.png; ^=tile_spike.png', SolidTiles='#dBS'),
        C('PhysicsWorld', 'Physics', GravityY='22', SolidEdges='False'),
        C('Clock', 'Frame', TimerInterval='30', TimerEnabled='False'),
        C('TinyDB', 'TinyDB1', Namespace=gid)] + scenery('GameCanvas', SIDE_SCENERY) + audio('music_game.wav', dict(
            BASE_SFX, SfxJump=('sfx_jump.wav', 120), SfxCoin=('sfx_coin.wav', 60), SfxHit=('sfx_hit.wav', 300),
            SfxStomp=('sfx_stomp.wav', 120)))
    enemy = lambda: list_select(gget('enemies'), lget('i'))
    edir = lambda: list_select(gget('edirs'), lget('i'))
    tile = lambda ch: eq(lget('tile'), text(ch))
    game_blocks = game_common() + [
        gdecl('maps', make_list(*[text(m) for m in maps])),
        gdecl('enemies', make_list(*[comp('ImageSprite', 'Slime%d' % i) for i in (1, 2, 3)])),
        gdecl('edirs', make_list(num(-1), num(-1), num(-1))),
        gdecl('dir', num(0)), gdecl('anim', text('')), gdecl('spawnX', num(0)), gdecl('spawnY', num(0)),
        hud_update(),
        proc('startLevel', [],
             gset('score', num(0)), gset('lives', num(3)), gset('dir', num(0)), gset('anim', text('')),
             set_('TileMap', 'Level', 'Map', list_select(gget('maps'), gget('level'))),
             call('TileMap', 'Level', 'FitWorldToMap'),
             call(*PW, 'Clear'), call(*PW, 'AddTileMap', comp('TileMap', 'Level')),
             local([('p', list_select(call('TileMap', 'Level', 'FindTiles', text('P')), num(1)))],
                   gset('spawnX', call('TileMap', 'Level', 'TileX', list_select(lget('p'), num(1)))),
                   gset('spawnY', sub(call('TileMap', 'Level', 'TileY', list_select(lget('p'), num(2))), num(2)))),
             call('TileMap', 'Level', 'ReplaceTiles', text('P'), text('')),
             call('ImageSprite', 'Hero', 'MoveTo', gget('spawnX'), gget('spawnY')),
             call(*PW, 'AddBody', HERO, text('dynamic')),
             call(*PW, 'SetCollisionBox', HERO, text('box'), num(22), num(30), num(0), num(1)),
             call(*PW, 'SetFriction', HERO, num(0)),
             local([('spots', call('TileMap', 'Level', 'FindTiles', text('E')))],
                   for_range('i', num(1), num(3),
                             if_(cmp('LTE', lget('i'), list_length(lget('spots'))),
                                 [local([('pos', list_select(lget('spots'), lget('i')))],
                                        call_any('ImageSprite', 'MoveTo', enemy(),
                                                 call('TileMap', 'Level', 'TileX', list_select(lget('pos'), num(1))),
                                                 call('TileMap', 'Level', 'TileY', list_select(lget('pos'), num(2))))),
                                  set_any('ImageSprite', 'Visible', enemy(), true()),
                                  call(*PW, 'AddBody', enemy(), text('dynamic')),
                                  call(*PW, 'SetFriction', enemy(), num(0)),
                                  list_replace(gget('edirs'), lget('i'), num(-1))],
                                 set_any('ImageSprite', 'Visible', enemy(), false())))),
             call('TileMap', 'Level', 'ReplaceTiles', text('E'), text('')),
             call('Canvas', 'GameCanvas', 'FollowSprite', HERO),
             pcall('updateHud'), pcall('hidePanel')),
        proc('hurt', [],
             if_(gget('playing'),
                 [sfx('SfxHit'), gset('lives', sub(gget('lives'), num(1))), pcall('updateHud'),
                  if_(cmp('LTE', gget('lives'), num(0)), pcall('loseGame'),
                      [call('ImageSprite', 'Hero', 'MoveTo', gget('spawnX'), gget('spawnY')),
                       call(*PW, 'SetVelocity', HERO, num(0), num(0))])])),
        proc('setAnim', ['name'],
             if_(not_(eq(lget('name'), gget('anim'))),
                 [gset('anim', lget('name')),
                  elif_((eq(lget('name'), text('walk')),
                         [call('ImageSprite', 'Hero', 'PlayCostumes', text('hero_walk1.png,hero_walk2.png'), num(120))]),
                        els=[call('ImageSprite', 'Hero', 'StopCostumes'),
                             set_('ImageSprite', 'Hero', 'Picture',
                                  choose(eq(lget('name'), text('jump')), text('hero_jump.png'), text('hero_idle.png')))])])),
        event('Clock', 'Frame', 'Timer',
              if_(gget('playing'), [
                  call(*PW, 'SetVelocity', HERO, mul(gget('dir'), num(190)), call(*PW, 'VelocityY', HERO)),
                  if_(not_(eq(gget('dir'), num(0))),
                      set_('ImageSprite', 'Hero', 'FlipHorizontal', cmp('LT', gget('dir'), num(0)))),
                  elif_((not_(call(*PW, 'IsOnGround', HERO)), [pcall('setAnim', text('jump'), params=['name'])]),
                        (not_(eq(gget('dir'), num(0))), [pcall('setAnim', text('walk'), params=['name'])]),
                        els=[pcall('setAnim', text('idle'), params=['name'])]),
                  if_(cmp('LT', get('ImageSprite', 'Hero', 'X'), num(0)), set_('ImageSprite', 'Hero', 'X', num(0))),
                  if_(cmp('GT', get('ImageSprite', 'Hero', 'Y'), get('TileMap', 'Level', 'MapHeight')), pcall('hurt')),
                  for_range('i', num(1), num(3),
                            if_(get_any('ImageSprite', 'Visible', enemy()), [
                                if_(and_(call(*PW, 'IsOnGround', enemy()),
                                         or_(cmp('LT', abs_(call(*PW, 'VelocityX', enemy())), num(5)),
                                             not_(call('TileMap', 'Level', 'IsSolidAt',
                                                       add(get_any('ImageSprite', 'X', enemy()),
                                                           choose(cmp('GT', edir(), num(0)), num(38), num(-4))),
                                                       add(get_any('ImageSprite', 'Y', enemy()), num(36)))))),
                                    list_replace(gget('edirs'), lget('i'), neg(edir()))),
                                call(*PW, 'SetVelocity', enemy(), mul(edir(), num(70)),
                                     call(*PW, 'VelocityY', enemy())),
                                if_(cmp('GT', get_any('ImageSprite', 'Y', enemy()),
                                        get('TileMap', 'Level', 'MapHeight')),
                                    [set_any('ImageSprite', 'Visible', enemy(), false()),
                                     call(*PW, 'RemoveBody', enemy())])]))])),
        event('Button', 'LeftButton', 'TouchDown', gset('dir', num(-1))),
        event('Button', 'LeftButton', 'TouchUp', if_(eq(gget('dir'), num(-1)), gset('dir', num(0)))),
        event('Button', 'RightButton', 'TouchDown', gset('dir', num(1))),
        event('Button', 'RightButton', 'TouchUp', if_(eq(gget('dir'), num(1)), gset('dir', num(0)))),
        event('Button', 'JumpButton', 'TouchDown',
              if_(and_(gget('playing'), call(*PW, 'IsOnGround', HERO)),
                  [call(*PW, 'SetVelocity', HERO, call(*PW, 'VelocityX', HERO), num(-560)), sfx('SfxJump')])),
        event(*PW, 'TileTouched',
              if_(and_(gget('playing'), eq(lget('sprite'), HERO)),
                  elif_((tile('o'), [call('TileMap', 'Level', 'SetTile', lget('column'), lget('row'), text('')),
                                     sfx('SfxCoin'), gset('score', add(gget('score'), num(10))), pcall('updateHud')]),
                        (tile('^'), [pcall('hurt')]),
                        (tile('F'), [gset('score', add(gget('score'), mul(gget('lives'), num(100)))),
                                     pcall('updateHud'), pcall('winLevel')])))),
        event(*PW, 'Collision',
              local([('other', choose(eq(lget('spriteA'), HERO), lget('spriteB'),
                                      choose(eq(lget('spriteB'), HERO), lget('spriteA'), text(''))))],
                    if_(and_(gget('playing'), list_is_in(lget('other'), gget('enemies'))),
                        if_(cmp('LT', add(get('ImageSprite', 'Hero', 'Y'), num(22)),
                                get_any('ImageSprite', 'Y', lget('other'))),
                            [set_any('ImageSprite', 'Visible', lget('other'), false()),
                             call(*PW, 'RemoveBody', lget('other')),
                             call(*PW, 'SetVelocity', HERO, call(*PW, 'VelocityX', HERO), num(-420)), sfx('SfxStomp'),
                             gset('score', add(gget('score'), num(50))), pcall('updateHud')],
                            pcall('hurt'))))),
    ]
    form = dict(FULL, ScreenOrientation='landscape', BackgroundColor='&HFF1B1B2F')
    game(gid, 'sports_esports', [
        menu_screen(gid, '&HFFE53935', '&HFF00897B', 'landscape'),
        levels_screen(gid, '&HFF00897B', 'landscape'),
        ('Game', game_comps, game_blocks, form)],
        UI_ICONS + AUDIO_FILES + ['sfx_jump.wav', 'sfx_coin.wav', 'sfx_hit.wav', 'sfx_stomp.wav', 'bg_sky.png',
                                  'para_clouds.png', 'para_mountains.png', 'para_hills.png'] +
        ['pad_left.png', 'pad_right.png', 'pad_up.png', 'bg_menu.png', 'hero_idle.png',
                    'hero_walk1.png', 'hero_walk2.png', 'hero_jump.png', 'slime1.png', 'slime2.png', 'tile_grass.png',
                    'tile_dirt.png', 'tile_brick.png', 'tile_stone.png', 'tile_coin.png', 'tile_flag.png',
                    'tile_spike.png'])


def list_is_in(item, lst):
    return ('<block type="lists_is_in" id="%s">%s</block>'
            % (bid(), '<value name="ITEM">%s</value><value name="LIST">%s</value>' % (item, lst)))



def sqrt_(v):
    return single('ROOT', v)


def place_procs(PW):
    """placeAll(marker, sprites): puts one sprite on each map marker, bottom on the tile, hides the rest."""
    spr = lambda: list_select(lget('sprites'), lget('i'))
    return proc('placeAll', ['marker', 'sprites'],
                local([('spots', call('TileMap', 'Level', 'FindTiles', lget('marker')))],
                      for_range('i', num(1), list_length(lget('sprites')),
                                if_(cmp('LTE', lget('i'), list_length(lget('spots'))),
                                    [local([('pos', list_select(lget('spots'), lget('i')))],
                                           call_any('ImageSprite', 'MoveTo', spr(),
                                                    add(call('TileMap', 'Level', 'TileX', list_select(lget('pos'), num(1))),
                                                        div(sub(get('TileMap', 'Level', 'TileSize'), get_any('ImageSprite', 'Width', spr())), num(2))),
                                                    sub(add(call('TileMap', 'Level', 'TileY', list_select(lget('pos'), num(2))),
                                                            get('TileMap', 'Level', 'TileSize')),
                                                        get_any('ImageSprite', 'Height', spr())))),
                                     set_any('ImageSprite', 'Visible', spr(), true()),
                                     call(*PW, 'AddBody', spr(), text('dynamic'))],
                                    set_any('ImageSprite', 'Visible', spr(), false()))),
                      call('TileMap', 'Level', 'ReplaceTiles', lget('marker'), text(''))))


def pad_row(*buttons):
    return C(H, 'Controls', *buttons, Width=FILL, BackgroundColor='&HFF263238', AlignVertical='2')


# ------------------------------------------------------------------ 2. Sky Tower: climb by hopping
def sky_tower():
    import random
    gid = 'SkyTower'
    maps = []
    for lv, rows in enumerate((36, 52, 68), 1):
        r = random.Random(40 + lv)
        g = [['W'] + ['.'] * 8 + ['W'] for _ in range(rows)]
        g[-1] = ['W'] * 10
        g[-2][4] = 'P'
        left = False
        row = rows - 4
        while row > 3:
            x = r.choice((1, 2)) if left else r.choice((5, 6))
            for k in range(3):
                g[row][x + k] = 'c'
            if r.random() < 0.55:
                g[row - 1][x + 1] = '*'
            elif lv > 1 and r.random() < 0.35 * lv:
                g[row - 1][x + r.choice((0, 2))] = '^'
            left = not left
            row -= 3
        top = row + 3
        for xx in range(1, 9):
            if g[top][xx] == 'c':
                g[top - 1][xx] = '.'
        cx = [xx for xx in range(1, 9) if g[top][xx] == 'c'][1]
        g[top - 1][cx] = 'G'
        maps.append('/'.join(''.join(x) for x in g))
    PW = ('PhysicsWorld', 'Physics')
    HOP = comp('ImageSprite', 'Hopper')
    tile = lambda ch: eq(lget('tile'), text(ch))
    game_comps = [
        hud(),
        C(V, 'GameArea',
          C('Canvas', 'GameCanvas', C('ImageSprite', 'Hopper', Picture='hopper_idle.png', Width='30', Height='30', Z='3'),
            Width=FILL, Height=FILL, BackgroundImage='bg_sky.png', BackgroundColor='&HFF0D1B3E'),
          pad_row(icon_button('LeftButton', 'pad_left.png', '72'), C('Label', 'PadGap', Width=FILL, Text=''),
                  icon_button('RightButton', 'pad_right.png', '72')),
          Width=FILL, Height=FILL),
        panel(),
        C('TileMap', 'Level', Canvas='GameCanvas', TileSize='32',
          Tiles='W=tile_wall.png; c=tile_cloud.png; *=tile_star.png; ^=tile_spike.png; G=tile_goal.png', SolidTiles='Wc'),
        C('PhysicsWorld', 'Physics', GravityY='22', SolidEdges='True'),
        C('Clock', 'Frame', TimerInterval='30', TimerEnabled='False'),
        C('TinyDB', 'TinyDB1', Namespace=gid)] + scenery('GameCanvas', [
            ('Stars', 'para_stars.png', 0, dict(ScrollFactorY='0.1', RepeatY='True')),
            ('NightClouds', 'para_clouds.png', 0.2, dict(ScrollFactorY='0.4', RepeatY='True', DriftSpeed='8'))]) + \
        audio('music_game.wav', dict(BASE_SFX, SfxJump=('sfx_jump.wav', 150), SfxCoin=('sfx_coin.wav', 60),
                                     SfxHit=('sfx_hit.wav', 300)))
    game_blocks = game_common() + [
        gdecl('maps', make_list(*[text(m) for m in maps])),
        gdecl('dir', num(0)), gdecl('spawnX', num(0)), gdecl('spawnY', num(0)),
        hud_update(),
        proc('startLevel', [],
             gset('score', num(0)), gset('lives', num(3)), gset('dir', num(0)),
             set_('TileMap', 'Level', 'Map', list_select(gget('maps'), gget('level'))),
             call('TileMap', 'Level', 'FitWorldToMap'),
             call(*PW, 'Clear'), call(*PW, 'AddTileMap', comp('TileMap', 'Level')),
             local([('p', list_select(call('TileMap', 'Level', 'FindTiles', text('P')), num(1)))],
                   gset('spawnX', call('TileMap', 'Level', 'TileX', list_select(lget('p'), num(1)))),
                   gset('spawnY', call('TileMap', 'Level', 'TileY', list_select(lget('p'), num(2))))),
             call('TileMap', 'Level', 'ReplaceTiles', text('P'), text('')),
             call('ImageSprite', 'Hopper', 'MoveTo', gget('spawnX'), gget('spawnY')),
             call(*PW, 'AddBody', HOP, text('dynamic')), call(*PW, 'SetFriction', HOP, num(0)),
             call('Canvas', 'GameCanvas', 'FollowSprite', HOP),
             pcall('updateHud'), pcall('hidePanel')),
        proc('hurt', [],
             if_(gget('playing'),
                 [sfx('SfxHit'), gset('lives', sub(gget('lives'), num(1))), pcall('updateHud'),
                  if_(cmp('LTE', gget('lives'), num(0)), pcall('loseGame'),
                      [call('ImageSprite', 'Hopper', 'MoveTo', gget('spawnX'), gget('spawnY')),
                       call(*PW, 'SetVelocity', HOP, num(0), num(0))])])),
        event('Clock', 'Frame', 'Timer',
              if_(gget('playing'), [
                  if_(call(*PW, 'IsOnGround', HOP),
                      [call(*PW, 'SetVelocity', HOP, mul(gget('dir'), num(150)), num(-640)), sfx('SfxJump'),
                       set_('ImageSprite', 'Hopper', 'Picture', text('hopper_jump.png'))],
                      call(*PW, 'SetVelocity', HOP, mul(gget('dir'), num(150)), call(*PW, 'VelocityY', HOP))),
                  if_(cmp('GT', call(*PW, 'VelocityY', HOP), num(0)),
                      set_('ImageSprite', 'Hopper', 'Picture', text('hopper_idle.png'))),
                  if_(not_(eq(gget('dir'), num(0))),
                      set_('ImageSprite', 'Hopper', 'FlipHorizontal', cmp('LT', gget('dir'), num(0))))])),
        event('Button', 'LeftButton', 'TouchDown', gset('dir', num(-1))),
        event('Button', 'LeftButton', 'TouchUp', if_(eq(gget('dir'), num(-1)), gset('dir', num(0)))),
        event('Button', 'RightButton', 'TouchDown', gset('dir', num(1))),
        event('Button', 'RightButton', 'TouchUp', if_(eq(gget('dir'), num(1)), gset('dir', num(0)))),
        event(*PW, 'TileTouched',
              if_(gget('playing'),
                  elif_((tile('*'), [call('TileMap', 'Level', 'SetTile', lget('column'), lget('row'), text('')),
                                     sfx('SfxCoin'), gset('score', add(gget('score'), num(25))), pcall('updateHud')]),
                        (tile('^'), [pcall('hurt')]),
                        (tile('G'), [gset('score', add(gget('score'), mul(gget('lives'), num(100)))),
                                     pcall('updateHud'), pcall('winLevel')])))),
    ]
    form = dict(FULL, ScreenOrientation='portrait', BackgroundColor='&HFF0D1B3E')
    game(gid, 'stairs', [
        menu_screen(gid, '&HFF7E57C2', '&HFF26A69A', 'portrait'),
        levels_screen(gid, '&HFF7E57C2', 'portrait'),
        ('Game', game_comps, game_blocks, form)],
        UI_ICONS + AUDIO_FILES + ['sfx_jump.wav', 'sfx_coin.wav', 'sfx_hit.wav', 'bg_sky.png', 'para_stars.png',
                                  'para_clouds.png'] +
        ['pad_left.png', 'pad_right.png', 'bg_menu.png', 'hopper_idle.png', 'hopper_jump.png',
                    'tile_cloud.png', 'tile_wall.png', 'tile_star.png', 'tile_spike.png', 'tile_goal.png'])


# ------------------------------------------------------------------ 3. Turbo Lanes: top-down race
def turbo_lanes():
    import random
    gid = 'TurboLanes'
    maps = []
    for lv, n in enumerate((90, 130, 170), 1):
        r = random.Random(70 + lv)
        rows = ['gLrlrlrRg'] * 4 + ['gLFFFFFRg']
        for i in range(n):
            row = list('gLrlrlrRg')
            if 8 < i < n - 6 and r.random() < 0.10 + 0.04 * lv:
                row[r.randint(2, 6)] = 'o'
            if 8 < i < n - 6 and r.random() < 0.06:
                row[r.randint(2, 6)] = 'b'
            rows.append(''.join(row))
        maps.append('/'.join(rows))
    cars = [C('ImageSprite', 'Car%d' % i, Picture='car_%d.png' % i, Width='30', Height='36', Z='2') for i in (1, 2, 3, 4)]
    game_comps = [
        hud(),
        C(V, 'GameArea',
          C('Canvas', 'Track', C('ImageSprite', 'Player', Picture='car_player.png', Width='30', Height='36', Z='3'), *cars,
            Width=FILL, Height=FILL, BackgroundColor='&HFF2E7D32'),
          pad_row(icon_button('LeftButton', 'pad_left.png', '72'), C('Label', 'PadGap', Width=FILL, Text=''),
                  icon_button('RightButton', 'pad_right.png', '72')),
          Width=FILL, Height=FILL),
        panel(),
        C('TileMap', 'Level', Canvas='Track', TileSize='40',
          Tiles='g=tile_grass.png; L=tile_edge_l.png; R=tile_edge_r.png; r=tile_road.png; l=tile_line.png; '
                'F=tile_finish.png; o=tile_oil.png; b=tile_boost.png'),
        C('Clock', 'Frame', TimerInterval='30', TimerEnabled='False'),
        C('TinyDB', 'TinyDB1', Namespace=gid)] + audio('music_game.wav', dict(
            BASE_SFX, SfxSlip=('sfx_slip.wav', 500), SfxBoost=('sfx_boost.wav', 1500), SfxCrash=('sfx_crash.wav', 300)))
    car = lambda: list_select(gget('cars'), lget('i'))
    PX = lambda: get('ImageSprite', 'Player', 'X')
    PY = lambda: get('ImageSprite', 'Player', 'Y')
    recycle = lambda: [set_any('ImageSprite', 'Y', car(), sub(PY(), rand(num(450), num(900)))),
                       set_any('ImageSprite', 'X', car(), add(num(85), mul(num(40), rand(num(0), num(4))))),
                       list_replace(gget('cspeed'), lget('i'), rand(num(2), add(num(2), gget('level'))))]
    game_blocks = game_common(physics=False) + [
        gdecl('maps', make_list(*[text(m) for m in maps])),
        gdecl('cars', make_list(*[comp('ImageSprite', 'Car%d' % i) for i in (1, 2, 3, 4)])),
        gdecl('cspeed', make_list(num(3), num(3), num(3), num(3))),
        gdecl('dir', num(0)), gdecl('speed', num(0)), gdecl('slip', num(0)), gdecl('boost', num(0)),
        gdecl('hit', num(0)), gdecl('startY', num(0)),
        hud_update(),
        proc('startLevel', [],
             gset('score', num(0)), gset('lives', num(3)), gset('dir', num(0)), gset('speed', num(0)),
             gset('slip', num(0)), gset('boost', num(0)), gset('hit', num(0)),
             set_('TileMap', 'Level', 'Map', list_select(gget('maps'), gget('level'))),
             call('TileMap', 'Level', 'FitWorldToMap'),
             gset('startY', sub(get('TileMap', 'Level', 'MapHeight'), num(120))),
             call('ImageSprite', 'Player', 'MoveTo', num(165), gget('startY')),
             for_range('i', num(1), num(4),
                       set_any('ImageSprite', 'Y', car(), sub(gget('startY'), mul(lget('i'), num(260)))),
                       set_any('ImageSprite', 'X', car(), add(num(85), mul(num(40), rand(num(0), num(4))))),
                       list_replace(gget('cspeed'), lget('i'), rand(num(2), add(num(2), gget('level'))))),
             call('Canvas', 'Track', 'FollowSprite', comp('ImageSprite', 'Player')),
             pcall('updateHud'), pcall('hidePanel')),
        event('Clock', 'Frame', 'Timer',
              if_(gget('playing'), [
                  elif_((cmp('GT', gget('boost'), num(0)), [gset('boost', sub(gget('boost'), num(1))), gset('speed', num(13))]),
                        els=[gset('speed', min_(add(gget('speed'), num(0.25)), add(num(7), gget('level'))))]),
                  if_(cmp('GT', gget('slip'), num(0)),
                      [gset('slip', sub(gget('slip'), num(1))), gset('speed', min_(gget('speed'), num(4))),
                       set_('ImageSprite', 'Player', 'X', add(PX(), rand(num(-4), num(4))))]),
                  if_(cmp('GT', gget('hit'), num(0)), gset('hit', sub(gget('hit'), num(1)))),
                  set_('ImageSprite', 'Player', 'X', max_(num(84), min_(num(246), add(PX(), mul(gget('dir'), num(6)))))),
                  set_('ImageSprite', 'Player', 'Y', sub(PY(), gget('speed'))),
                  gset('score', round_(div(sub(gget('startY'), PY()), num(10)))),
                  set_('Label', 'ScoreLabel', 'Text', join(T('g.score'), text(' '), gget('score'))),
                  local([('t', call('TileMap', 'Level', 'TileAt', add(PX(), num(15)), add(PY(), num(18))))],
                        elif_((eq(lget('t'), text('o')), [if_(eq(gget('slip'), num(0)),
                                                              [gset('slip', num(25)), sfx('SfxSlip')])]),
                              (eq(lget('t'), text('b')), [if_(eq(gget('boost'), num(0)), sfx('SfxBoost')),
                                                          gset('boost', num(40))]),
                              (eq(lget('t'), text('F')), [gset('score', add(gget('score'), mul(gget('lives'), num(200)))),
                                                         pcall('updateHud'), pcall('winLevel')]))),
                  for_range('i', num(1), num(4),
                            set_any('ImageSprite', 'Y', car(),
                                    sub(get_any('ImageSprite', 'Y', car()), list_select(gget('cspeed'), lget('i')))),
                            if_(cmp('GT', get_any('ImageSprite', 'Y', car()), add(PY(), num(450))), recycle()))])),
        event('ImageSprite', 'Player', 'CollidedWith',
              if_(and_(gget('playing'), eq(gget('hit'), num(0))),
                  [sfx('SfxCrash'), gset('hit', num(30)), gset('speed', num(1)), gset('lives', sub(gget('lives'), num(1))),
                   set_any('ImageSprite', 'Y', lget('other'), sub(get_any('ImageSprite', 'Y', lget('other')), num(140))),
                   pcall('updateHud'),
                   if_(cmp('LTE', gget('lives'), num(0)), pcall('loseGame'))])),
        event('Button', 'LeftButton', 'TouchDown', gset('dir', num(-1))),
        event('Button', 'LeftButton', 'TouchUp', if_(eq(gget('dir'), num(-1)), gset('dir', num(0)))),
        event('Button', 'RightButton', 'TouchDown', gset('dir', num(1))),
        event('Button', 'RightButton', 'TouchUp', if_(eq(gget('dir'), num(1)), gset('dir', num(0)))),
    ]
    form = dict(FULL, ScreenOrientation='portrait', BackgroundColor='&HFF1B1B2F')
    game(gid, 'directions_car', [
        menu_screen(gid, '&HFFF4511E', '&HFF3949AB', 'portrait'),
        levels_screen(gid, '&HFF3949AB', 'portrait'),
        ('Game', game_comps, game_blocks, form)],
        UI_ICONS + AUDIO_FILES + ['sfx_slip.wav', 'sfx_boost.wav', 'sfx_crash.wav'] +
        ['pad_left.png', 'pad_right.png', 'bg_menu.png', 'car_player.png', 'car_1.png', 'car_2.png', 'car_3.png',
                    'car_4.png', 'tile_grass.png', 'tile_edge_l.png', 'tile_edge_r.png', 'tile_road.png', 'tile_line.png',
                    'tile_finish.png', 'tile_oil.png', 'tile_boost.png'])


# ------------------------------------------------------------------ 4. Castle Catapult: aim, launch, knock down
def castle_catapult():
    gid = 'CastleCatapult'
    G = ('g', 'g')
    mk = lambda items: level_map(44, (), items, rows=18, ground=G)
    maps = [
        mk([(30, 15, 'C C   M C'), (31, 14, 'K'), (38, 14, 'C'), (31, 13, 'M'), (38, 13, 'M')]),
        mk([(28, 15, 'C C    CMC'), (28, 14, 'C C    C C'), (29, 13, 'K'), (36, 13, 'K'), (29, 12, 'M'),
            (36, 12, 'M')]),
        mk([(26, 15, 'C'), (26, 14, 'C'), (26, 13, 'C'), (26, 12, 'C'), (33, 15, 'CMC    C'), (33, 14, 'C C    C'),
            (34, 13, 'K'), (34, 12, 'M'), (40, 13, 'M')]),
    ]
    PW = ('PhysicsWorld', 'Physics')
    STONE = comp('ImageSprite', 'Stone')
    crates = [C('ImageSprite', 'Crate%d' % i, Picture='crate.png', Width='32', Height='32', Visible='False') for i in range(1, 11)]
    grumps = [C('ImageSprite', 'Grump%d' % i, Picture='grump.png', Width='30', Height='28', Visible='False', Z='2') for i in (1, 2, 3)]
    planks = [C('ImageSprite', 'Plank%d' % i, Picture='plank.png', Width='96', Height='16', Visible='False') for i in (1, 2)]
    game_comps = [
        hud(),
        C(V, 'GameArea',
          C('Canvas', 'Field',
            C('ImageSprite', 'Sling', Picture='sling.png', Width='40', Height='52', Z='1'),
            C('ImageSprite', 'Stone', Picture='stone.png', Width='26', Height='26', Z='4'), *crates, *grumps, *planks,
            Width=FILL, Height=FILL, BackgroundImage='bg_sky.png', BackgroundColor='&HFF81D4FA'),
          Width=FILL, Height=FILL),
        panel(),
        C('TileMap', 'Level', Canvas='Field', TileSize='32', Tiles='g=ground.png', SolidTiles='g'),
        C('PhysicsWorld', 'Physics', GravityY='9.8', SolidEdges='True'),
        C('Clock', 'Frame', TimerInterval='30', TimerEnabled='False'),
        C('TinyDB', 'TinyDB1', Namespace=gid)] + scenery('Field', SIDE_SCENERY) + audio('music_game.wav', dict(
            BASE_SFX, SfxShoot=('sfx_shoot.wav', 200), SfxPop=('sfx_pop.wav', 100)))
    lst = lambda names: make_list(*[comp('ImageSprite', n) for n in names])
    g_ = lambda: list_select(gget('grumps'), lget('i'))
    SX = lambda: get('ImageSprite', 'Stone', 'X')
    SY = lambda: get('ImageSprite', 'Stone', 'Y')
    speed_of = lambda sp: add(abs_(call(*PW, 'VelocityX', sp)), abs_(call(*PW, 'VelocityY', sp)))
    game_blocks = game_common() + [
        gdecl('maps', make_list(*[text(m) for m in maps])),
        gdecl('crates', lst(['Crate%d' % i for i in range(1, 11)])),
        gdecl('grumps', lst(['Grump%d' % i for i in (1, 2, 3)])),
        gdecl('planks', lst(['Plank1', 'Plank2'])),
        gdecl('ax', num(0)), gdecl('ay', num(0)), gdecl('left', num(0)), gdecl('flying', false()),
        gdecl('aiming', false()), gdecl('ticks', num(0)),
        hud_update(lives=False, extra=join(T('g.shots'), text(' '), gget('lives'))),
        place_procs(PW),
        proc('readyStone', [],
             gset('flying', false()), gset('ticks', num(0)),
             if_(call(*PW, 'HasBody', STONE), call(*PW, 'RemoveBody', STONE)),
             call('ImageSprite', 'Stone', 'MoveTo', sub(gget('ax'), num(13)), sub(gget('ay'), num(13))),
             call('Canvas', 'Field', 'StopFollowing'),
             call('Canvas', 'Field', 'CenterCameraOn', add(gget('ax'), num(220)), gget('ay'))),
        proc('startLevel', [],
             gset('score', num(0)), gset('lives', num(3)), gset('aiming', false()),
             set_('TileMap', 'Level', 'Map', list_select(gget('maps'), gget('level'))),
             call('TileMap', 'Level', 'FitWorldToMap'),
             call(*PW, 'Clear'), call(*PW, 'AddTileMap', comp('TileMap', 'Level')),
             pcall('placeAll', text('C'), gget('crates'), params=['marker', 'sprites']),
             pcall('placeAll', text('K'), gget('planks'), params=['marker', 'sprites']),
             pcall('placeAll', text('M'), gget('grumps'), params=['marker', 'sprites']),
             for_range('i', num(1), num(3), set_any('ImageSprite', 'Picture', g_(), text('grump.png'))),
             gset('left', num(0)),
             for_range('i', num(1), num(3), if_(get_any('ImageSprite', 'Visible', g_()), gset('left', add(gget('left'), num(1))))),
             gset('ax', num(120)), gset('ay', sub(call('TileMap', 'Level', 'TileY', num(16)), num(60))),
             call('ImageSprite', 'Sling', 'MoveTo', num(100), sub(call('TileMap', 'Level', 'TileY', num(16)), num(52))),
             pcall('readyStone'), pcall('updateHud'), pcall('hidePanel')),
        proc('pop', ['g'],
             if_(get_any('ImageSprite', 'Visible', lget('g')),
                 [sfx('SfxPop'), set_any('ImageSprite', 'Visible', lget('g'), false()), call(*PW, 'RemoveBody', lget('g')),
                  gset('left', sub(gget('left'), num(1))), gset('score', add(gget('score'), num(500))), pcall('updateHud'),
                  if_(eq(gget('left'), num(0)),
                      [gset('score', add(gget('score'), mul(gget('lives'), num(200)))), pcall('updateHud'),
                       pcall('winLevel')])])),
        event('ImageSprite', 'Stone', 'Dragged',
              if_(and_(gget('playing'), not_(gget('flying'))),
                  [gset('aiming', true()),
                   local([('dx', sub(lget('currentX'), gget('ax'))), ('dy', sub(lget('currentY'), gget('ay')))],
                         local([('d', max_(num(1), sqrt_(add(mul(lget('dx'), lget('dx')), mul(lget('dy'), lget('dy'))))))],
                               if_(cmp('GT', lget('d'), num(80)),
                                   [lset('dx', mul(lget('dx'), div(num(80), lget('d')))),
                                    lset('dy', mul(lget('dy'), div(num(80), lget('d'))))]),
                               call('ImageSprite', 'Stone', 'MoveTo', add(gget('ax'), sub(lget('dx'), num(13))),
                                    add(gget('ay'), sub(lget('dy'), num(13))))))])),
        event('Canvas', 'Field', 'TouchUp',
              if_(and_(gget('aiming'), not_(gget('flying'))),
                  [gset('aiming', false()), gset('flying', true()), gset('ticks', num(0)),
                   sfx('SfxShoot'), call(*PW, 'AddBody', STONE, text('dynamic')), call(*PW, 'SetMass', STONE, num(4)),
                   call(*PW, 'SetVelocity', STONE, mul(sub(gget('ax'), add(SX(), num(13))), num(10)),
                        mul(sub(gget('ay'), add(SY(), num(13))), num(10))),
                   call('Canvas', 'Field', 'FollowSprite', STONE)])),
        event('Clock', 'Frame', 'Timer',
              if_(and_(gget('playing'), gget('flying')), [
                  gset('ticks', add(gget('ticks'), num(1))),
                  if_(or_(cmp('GT', gget('ticks'), num(170)),
                          and_(cmp('GT', gget('ticks'), num(40)),
                               cmp('LT', speed_of(STONE), num(20)))),
                      [gset('lives', sub(gget('lives'), num(1))), pcall('updateHud'),
                       if_(cmp('LTE', gget('lives'), num(0)), pcall('loseGame'), pcall('readyStone'))])])),
        event(*PW, 'Collision',
              for_range('i', num(1), num(3),
                        if_(and_(gget('playing'), or_(eq(lget('spriteA'), g_()), eq(lget('spriteB'), g_()))),
                            if_(cmp('GT', add(speed_of(lget('spriteA')), speed_of(lget('spriteB'))), num(260)),
                                pcall('pop', g_(), params=['g']))))),
        event(*PW, 'TileTouched',
              for_range('i', num(1), num(3),
                        if_(and_(gget('playing'), eq(lget('sprite'), g_())),
                            if_(cmp('GT', speed_of(g_()), num(260)), pcall('pop', g_(), params=['g']))))),
    ]
    form = dict(FULL, ScreenOrientation='landscape', BackgroundColor='&HFF81D4FA')
    game(gid, 'castle', [
        menu_screen(gid, '&HFF8D6E63', '&HFF5E35B1', 'landscape'),
        levels_screen(gid, '&HFF8D6E63', 'landscape'),
        ('Game', game_comps, game_blocks, form)],
        UI_ICONS + AUDIO_FILES + ['sfx_shoot.wav', 'sfx_pop.wav', 'bg_sky.png', 'para_clouds.png',
                                  'para_mountains.png', 'para_hills.png'] +
        ['bg_menu.png', 'stone.png', 'crate.png', 'plank.png', 'grump.png', 'grump_hit.png',
                    'sling.png', 'ground.png'])


# ------------------------------------------------------------------ 5. Buzzy Flight: tap to fly between flowers
def buzzy_flight():
    gid = 'BuzzyFlight'
    tops = [C('ImageSprite', 'Top%d' % i, Picture='stem_top.png', Width='56', Height='420', Z='2') for i in (1, 2, 3)]
    bottoms = [C('ImageSprite', 'Bottom%d' % i, Picture='stem_bottom.png', Width='56', Height='420', Z='2') for i in (1, 2, 3)]
    game_comps = [
        hud(),
        C(V, 'GameArea',
          C('Canvas', 'Sky',
            C('ImageSprite', 'Bee', Picture='bee1.png', Costumes='bee1.png,bee2.png', CostumesPlaying='True',
              CostumeInterval='120', Width='42', Height='42', Rotates='True', Z='3'), *tops, *bottoms,
            Width=FILL, Height=FILL, BackgroundImage='bg_sky.png', BackgroundColor='&HFF80DEEA'),
          white_label('TapLabel', '{{g.tap}}', '20', FontBold='True', Width=FILL, BackgroundColor='&H66000000'),
          Width=FILL, Height=FILL),
        panel(),
        C('Clock', 'Frame', TimerInterval='30', TimerEnabled='False'),
        C('TinyDB', 'TinyDB1', Namespace=gid)] + scenery('Sky', [
            ('FarClouds', 'para_clouds.png', 0, dict(DriftSpeed='-12')),
            ('Mountains', 'para_mountains.png', 0, dict(DriftSpeed='-20')),
            ('Hills', 'para_hills.png', 0, dict(DriftSpeed='-55'))]) + audio('music_game.wav', dict(
                BASE_SFX, SfxFlap=('sfx_flap.wav', 80), SfxCoin=('sfx_coin.wav', 60)))
    W = lambda: get('Canvas', 'Sky', 'WorldWidth')
    Hh = lambda: get('Canvas', 'Sky', 'WorldHeight')
    top = lambda: list_select(gget('tops'), lget('i'))
    bot = lambda: list_select(gget('bottoms'), lget('i'))
    BY = lambda: get('ImageSprite', 'Bee', 'Y')
    game_blocks = game_common(physics=False) + [
        gdecl('tops', make_list(*[comp('ImageSprite', 'Top%d' % i) for i in (1, 2, 3)])),
        gdecl('bottoms', make_list(*[comp('ImageSprite', 'Bottom%d' % i) for i in (1, 2, 3)])),
        gdecl('passed', make_list(false(), false(), false())),
        gdecl('vy', num(0)), gdecl('started', false()), gdecl('speed', num(4)), gdecl('gap', num(170)),
        gdecl('target', num(10)),
        hud_update(lives=False, extra=join(T('g.goal'), text(' '), gget('target'))),
        proc('placePair', ['i', 'x'],
             local([('c', rand(num(130), sub(Hh(), num(130))))],
                   call_any('ImageSprite', 'MoveTo', top(), lget('x'), sub(sub(lget('c'), div(gget('gap'), num(2))), num(420))),
                   call_any('ImageSprite', 'MoveTo', bot(), lget('x'), add(lget('c'), div(gget('gap'), num(2))))),
             list_replace(gget('passed'), lget('i'), false())),
        proc('startLevel', [],
             gset('score', num(0)), gset('lives', num(1)), gset('vy', num(0)), gset('started', false()),
             gset('target', mul(gget('level'), num(10))), gset('speed', add(num(3), gget('level'))),
             gset('gap', sub(num(180), mul(gget('level'), num(10)))),
             set_('ImageSprite', 'Bee', 'Heading', num(0)),
             call('ImageSprite', 'Bee', 'MoveTo', mul(W(), num(0.25)), div(Hh(), num(2))),
             for_range('i', num(1), num(3),
                       pcall('placePair', lget('i'), add(W(), mul(sub(lget('i'), num(1)), num(200))), params=['i', 'x'])),
             set_('Label', 'TapLabel', 'Visible', true()),
             pcall('updateHud'), pcall('hidePanel')),
        event('Canvas', 'Sky', 'TouchDown',
              if_(gget('playing'),
                  [gset('started', true()), set_('Label', 'TapLabel', 'Visible', false()), gset('vy', num(-8.5)),
                   sfx('SfxFlap')])),
        event('Clock', 'Frame', 'Timer',
              if_(and_(gget('playing'), gget('started')), [
                  gset('vy', min_(num(12), add(gget('vy'), num(0.55)))),
                  set_('ImageSprite', 'Bee', 'Y', add(BY(), gget('vy'))),
                  set_('ImageSprite', 'Bee', 'Heading', max_(num(-35), min_(num(30), mul(gget('vy'), num(-4))))),
                  for_range('i', num(1), num(3),
                            set_any('ImageSprite', 'X', top(), sub(get_any('ImageSprite', 'X', top()), gget('speed'))),
                            set_any('ImageSprite', 'X', bot(), get_any('ImageSprite', 'X', top())),
                            if_(and_(not_(list_select(gget('passed'), lget('i'))),
                                     cmp('LT', add(get_any('ImageSprite', 'X', top()), num(56)), get('ImageSprite', 'Bee', 'X'))),
                                [list_replace(gget('passed'), lget('i'), true()), sfx('SfxCoin'),
                                 gset('score', add(gget('score'), num(1))),
                                 pcall('updateHud'), if_(cmp('GTE', gget('score'), gget('target')), pcall('winLevel'))]),
                            if_(cmp('LT', get_any('ImageSprite', 'X', top()), num(-60)),
                                pcall('placePair', lget('i'), add(get_any('ImageSprite', 'X', top()), num(600)), params=['i', 'x']))),
                  if_(or_(cmp('GT', BY(), sub(Hh(), num(40))), cmp('LT', BY(), num(-30))), pcall('loseGame'))])),
        event('ImageSprite', 'Bee', 'CollidedWith', if_(and_(gget('playing'), gget('started')), pcall('loseGame'))),
    ]
    form = dict(FULL, ScreenOrientation='portrait', BackgroundColor='&HFF80DEEA')
    game(gid, 'flutter_dash', [
        menu_screen(gid, '&HFFFFB300', '&HFF43A047', 'portrait'),
        levels_screen(gid, '&HFFFFB300', 'portrait'),
        ('Game', game_comps, game_blocks, form)],
        UI_ICONS + AUDIO_FILES + ['sfx_flap.wav', 'sfx_coin.wav', 'bg_sky.png', 'para_clouds.png',
                                  'para_mountains.png', 'para_hills.png'] +
        ['bg_menu.png', 'bee1.png', 'bee2.png', 'stem_top.png', 'stem_bottom.png'])


block_kingdom()
sky_tower()
turbo_lanes()
castle_catapult()
buzzy_flight()
