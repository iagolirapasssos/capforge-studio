import os
# Small DSL that writes App Inventor .scm and .bky content for the CapForge examples.
import itertools
import re
import json
from xml.sax.saxutils import escape

VERS = {c['name']: c['version'] for c in json.load(open(
    os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'build', 'components', 'simple_components.json')))}
YA_VERSION = '240'
LANG_VERSION = '41'
_ids = itertools.count(1)


def bid():
    return 'cf%04d' % next(_ids)


class Comp:
    def __init__(self, ctype, name, children=None, **props):
        self.type, self.name, self.children, self.props = ctype, name, children or [], props

    def json(self, uuid):
        d = {'$Name': self.name, '$Type': self.type, '$Version': VERS[self.type]}
        for k, v in self.props.items():
            d[k] = str(v)
        d['Uuid'] = str(uuid)
        if self.children:
            d['$Components'] = [c.json(uuid * 7 + i + 11) for i, c in enumerate(self.children)]
        return d


def C(ctype, name, *children, **props):
    return Comp(ctype, name, list(children), **props)


def screen(app_name, comps, name='Screen1', **props):
    form = {'$Name': name, '$Type': 'Form', '$Version': VERS['Form'], 'AppName': app_name,
            'Title': '{{title}}', 'Sizing': 'Responsive', 'Theme': 'AppTheme.Light.DarkActionBar',
            'ShowListsAsJson': 'True', 'AccentColor': '&HFFF97316', 'PrimaryColor': '&HFF4F46E5',
            'PrimaryColorDark': '&HFF3730A3', 'Uuid': '0'}
    for k, v in props.items():
        form[k] = str(v)
    form['$Components'] = [c.json(1000 + i * 101) for i, c in enumerate(comps)]
    return {'authURL': ['localhost'], 'YaVersion': YA_VERSION, 'Source': 'Form', 'Properties': form}


# ---- blocks ----
def _stmts(blocks):
    """Chain statement blocks with <next>."""
    blocks = [b for b in blocks if b]
    if not blocks:
        return ''
    out = blocks[-1]
    for b in reversed(blocks[:-1]):
        assert b.endswith('</block>'), b[:60]
        out = b[:-len('</block>')] + '<next>' + out + '</next></block>'
    return out


def _vals(names, values):
    return ''.join('<value name="%s">%s</value>' % (n, v) for n, v in zip(names, values) if v is not None)


def text(s):
    return '<block type="text" id="%s"><field name="TEXT">%s</field></block>' % (bid(), escape(str(s)))


def T(key):
    return text('{{%s}}' % key)


def num(n):
    return '<block type="math_number" id="%s"><field name="NUM">%s</field></block>' % (bid(), n)


def true():
    return '<block type="logic_boolean" id="%s"><field name="BOOL">TRUE</field></block>' % bid()


def false():
    return '<block type="logic_boolean" id="%s"><field name="BOOL">FALSE</field></block>' % bid()


def color(hexc):
    names = {'#ff0000': 'color_red', '#0000ff': 'color_blue', '#00ff00': 'color_green',
             '#000000': 'color_black', '#ffffff': 'color_white', '#ffc800': 'color_orange'}
    return '<block type="%s" id="%s"><field name="COLOR">%s</field></block>' % (names[hexc], bid(), hexc)


def event(ctype, inst, ev, *body, x=0, y=0):
    return ('<block type="component_event" id="%s" x="%d" y="%d"><mutation component_type="%s" '
            'is_generic="false" instance_name="%s" event_name="%s"></mutation>'
            '<field name="COMPONENT_SELECTOR">%s</field><statement name="DO">%s</statement></block>'
            % (bid(), x, y, ctype, inst, ev, inst, _stmts(body)))


def set_(ctype, inst, prop, value):
    return ('<block type="component_set_get" id="%s"><mutation component_type="%s" set_or_get="set" '
            'property_name="%s" is_generic="false" instance_name="%s"></mutation>'
            '<field name="COMPONENT_SELECTOR">%s</field><field name="PROP">%s</field>'
            '<value name="VALUE">%s</value></block>' % (bid(), ctype, prop, inst, inst, prop, value))


def get(ctype, inst, prop):
    return ('<block type="component_set_get" id="%s"><mutation component_type="%s" set_or_get="get" '
            'property_name="%s" is_generic="false" instance_name="%s"></mutation>'
            '<field name="COMPONENT_SELECTOR">%s</field><field name="PROP">%s</field></block>'
            % (bid(), ctype, prop, inst, inst, prop))


def call(ctype, inst, method, *args):
    return ('<block type="component_method" id="%s"><mutation component_type="%s" method_name="%s" '
            'is_generic="false" instance_name="%s"></mutation><field name="COMPONENT_SELECTOR">%s</field>%s</block>'
            % (bid(), ctype, method, inst, inst, _vals(['ARG%d' % i for i in range(len(args))], args)))


def gdecl(name, value, x=0, y=0):
    return ('<block type="global_declaration" id="%s" x="%d" y="%d"><field name="NAME">%s</field>'
            '<value name="VALUE">%s</value></block>' % (bid(), x, y, name, value))


def gget(name):
    return '<block type="lexical_variable_get" id="%s"><field name="VAR">global %s</field></block>' % (bid(), name)


def gset(name, value):
    return ('<block type="lexical_variable_set" id="%s"><field name="VAR">global %s</field>'
            '<value name="VALUE">%s</value></block>' % (bid(), name, value))


def lget(name):
    return '<block type="lexical_variable_get" id="%s"><field name="VAR">%s</field></block>' % (bid(), name)


def lset(name, value):
    return ('<block type="lexical_variable_set" id="%s"><field name="VAR">%s</field>'
            '<value name="VALUE">%s</value></block>' % (bid(), name, value))


def _nary(btype, prefix, items):
    return ('<block type="%s" id="%s"><mutation items="%d"></mutation>%s</block>'
            % (btype, bid(), len(items), _vals(['%s%d' % (prefix, i) for i in range(len(items))], items)))


def join(*items):
    return _nary('text_join', 'ADD', items)


def add(*items):
    return _nary('math_add', 'NUM', items)


def mul(*items):
    return _nary('math_multiply', 'NUM', items)


def sub(a, b):
    return '<block type="math_subtract" id="%s">%s</block>' % (bid(), _vals(['A', 'B'], [a, b]))


def div(a, b):
    return '<block type="math_division" id="%s">%s</block>' % (bid(), _vals(['A', 'B'], [a, b]))


def power(a, b):
    return '<block type="math_power" id="%s">%s</block>' % (bid(), _vals(['A', 'B'], [a, b]))


def rand(a, b):
    return '<block type="math_random_int" id="%s">%s</block>' % (bid(), _vals(['FROM', 'TO'], [a, b]))


def single(op, v):
    """op: ROOT ABS NEG LN EXP ROUND CEILING FLOOR"""
    return ('<block type="math_single" id="%s"><field name="OP">%s</field><value name="NUM">%s</value></block>'
            % (bid(), op, v))


def round_(v):
    return ('<block type="math_round" id="%s"><field name="OP">ROUND</field><value name="NUM">%s</value></block>'
            % (bid(), v))


def fmt(v, places):
    return ('<block type="math_format_as_decimal" id="%s">%s</block>'
            % (bid(), _vals(['NUM', 'PLACES'], [v, num(places)])))


def cmp(op, a, b):
    """op: EQ NEQ LT LTE GT GTE"""
    return ('<block type="math_compare" id="%s"><field name="OP">%s</field>%s</block>'
            % (bid(), op, _vals(['A', 'B'], [a, b])))


def eq(a, b):
    return ('<block type="logic_compare" id="%s"><field name="OP">EQ</field>%s</block>'
            % (bid(), _vals(['A', 'B'], [a, b])))


def not_(v):
    return '<block type="logic_negate" id="%s"><value name="BOOL">%s</value></block>' % (bid(), v)


def is_empty(v):
    return '<block type="text_isEmpty" id="%s"><value name="VALUE">%s</value></block>' % (bid(), v)


def if_(cond, then, els=None):
    then = then if isinstance(then, (list, tuple)) else [then]
    m = '<mutation else="1"></mutation>' if els is not None else ''
    out = ('<block type="controls_if" id="%s">%s<value name="IF0">%s</value><statement name="DO0">%s</statement>'
           % (bid(), m, cond, _stmts(then)))
    if els is not None:
        els = els if isinstance(els, (list, tuple)) else [els]
        out += '<statement name="ELSE">%s</statement>' % _stmts(els)
    return out + '</block>'


def choose(cond, a, b):
    return ('<block type="controls_choose" id="%s">%s</block>'
            % (bid(), _vals(['TEST', 'THENRETURN', 'ELSERETURN'], [cond, a, b])))


def for_range(var, start, end, *body):
    return ('<block type="controls_forRange" id="%s"><field name="VAR">%s</field>%s<statement name="DO">%s</statement></block>'
            % (bid(), var, _vals(['START', 'END', 'STEP'], [start, end, num(1)]), _stmts(body)))


def empty_list():
    return '<block type="lists_create_with" id="%s"><mutation items="0"></mutation></block>' % bid()


def make_list(*items):
    return _nary('lists_create_with', 'ADD', items)


def list_add(lst, item):
    return ('<block type="lists_add_items" id="%s"><mutation items="1"></mutation>%s</block>'
            % (bid(), _vals(['LIST', 'ITEM0'], [lst, item])))


def list_remove(lst, index):
    return ('<block type="lists_remove_item" id="%s">%s</block>' % (bid(), _vals(['LIST', 'INDEX'], [lst, index])))


def list_select(lst, index):
    return ('<block type="lists_select_item" id="%s">%s</block>' % (bid(), _vals(['LIST', 'NUM'], [lst, index])))


def list_length(lst):
    return '<block type="lists_length" id="%s"><value name="LIST">%s</value></block>' % (bid(), lst)


def segment(textv, start, length):
    return ('<block type="text_segment" id="%s">%s</block>'
            % (bid(), _vals(['TEXT', 'START', 'LENGTH'], [textv, start, length])))


def text_length(v):
    return '<block type="text_length" id="%s"><value name="VALUE">%s</value></block>' % (bid(), v)


_LAYOUT_FILE = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'layout.json')
# Heights of the top-level blocks of each example as Blockly draws them, in order, measured in the
# editor (see README). Blocks without a measure use an estimate.
LAYOUT = json.load(open(_LAYOUT_FILE)) if os.path.exists(_LAYOUT_FILE) else {}


def _height(b, key=None, i=0):
    known = LAYOUT.get(key) or []
    if i < len(known) and known[i]:
        return known[i]
    return int(48 + 24 * b.count('<value') + 27 * b.count('<next>') + 21 * b.count('<statement'))


def bky(*top, key=None):
    placed = []
    y = 20
    for i, b in enumerate(top):
        if b.startswith('<block') and ' x="0" y="0"' in b[:120]:
            b = b.replace(' x="0" y="0"', ' x="20" y="%d"' % y, 1)
            y += _height(b, key, i) + 28
        placed.append(b)
    return ('<xml xmlns="https://developers.google.com/blockly/xml">' + ''.join(placed) +
            '<yacodeblocks xmlns="http://www.w3.org/1999/xhtml" ya-version="%s" language-version="%s">'
            '</yacodeblocks></xml>' % (YA_VERSION, LANG_VERSION))


def event_any(ctype, ev, *body):
    """A generic event ("when any Button.Click") for components made at run time."""
    return ('<block type="component_event" id="%s" x="0" y="0"><mutation component_type="%s" '
            'is_generic="true" event_name="%s"></mutation><statement name="DO">%s</statement></block>'
            % (bid(), ctype, ev, _stmts(body)))


def opt(key, name):
    """A dropdown helper block, such as opt('LOBFValues', 'Slope')."""
    return ('<block type="helpers_dropdown" id="%s"><mutation key="%s"></mutation>'
            '<field name="OPTION">%s</field></block>' % (bid(), key, name))


def pair(k, v):
    return ('<block type="pair" id="%s"><value name="KEY">%s</value><value name="VALUE">%s</value></block>'
            % (bid(), text(k), v))


def dict_(*pairs):
    """A dictionary from (key, value-block) tuples."""
    return _nary('dictionaries_create_with', 'ADD', [pair(k, v) for k, v in pairs])


def comp(ctype, inst):
    return ('<block type="component_component_block" id="%s"><mutation component_type="%s" '
            'instance_name="%s"></mutation><field name="COMPONENT_SELECTOR">%s</field></block>'
            % (bid(), ctype, inst, inst))


def for_each(var, lst, *body):
    return ('<block type="controls_forEach" id="%s"><field name="VAR">%s</field><value name="LIST">%s</value>'
            '<statement name="DO">%s</statement></block>' % (bid(), var, lst, _stmts(body)))


def lookup(key, dct, notfound=None):
    return ('<block type="dictionaries_lookup" id="%s">%s</block>'
            % (bid(), _vals(['KEY', 'DICT', 'NOTFOUND'], [text(key), dct, notfound if notfound else text('')])))


# ---- procedures, generic component blocks, screens ----
def proc(name, args, *body, x=0, y=0):
    m = ''.join('<arg name="%s"></arg>' % a for a in args)
    f = ''.join('<field name="VAR%d">%s</field>' % (i, a) for i, a in enumerate(args))
    return ('<block type="procedures_defnoreturn" id="%s" x="%d" y="%d"><mutation>%s</mutation>'
            '<field name="NAME">%s</field>%s<statement name="STACK">%s</statement></block>'
            % (bid(), x, y, m, name, f, _stmts(body)))


def func(name, args, value, *body, x=0, y=0):
    """A procedure that returns value (body runs first through a do-block when given)."""
    if body:
        value = ('<block type="controls_do_then_return" id="%s"><statement name="STM">%s</statement>'
                 '<value name="VALUE">%s</value></block>' % (bid(), _stmts(body), value))
    m = ''.join('<arg name="%s"></arg>' % a for a in args)
    f = ''.join('<field name="VAR%d">%s</field>' % (i, a) for i, a in enumerate(args))
    return ('<block type="procedures_defreturn" id="%s" x="%d" y="%d"><mutation>%s</mutation>'
            '<field name="NAME">%s</field>%s<value name="RETURN">%s</value></block>'
            % (bid(), x, y, m, name, f, value))


def pcall(name, *args, params=()):
    m = ''.join('<arg name="%s"></arg>' % a for a in params)
    return ('<block type="procedures_callnoreturn" id="%s"><mutation name="%s">%s</mutation>'
            '<field name="PROCNAME">%s</field>%s</block>'
            % (bid(), name, m, name, _vals(['ARG%d' % i for i in range(len(args))], args)))


def fcall(name, *args, params=()):
    m = ''.join('<arg name="%s"></arg>' % a for a in params)
    return ('<block type="procedures_callreturn" id="%s"><mutation name="%s">%s</mutation>'
            '<field name="PROCNAME">%s</field>%s</block>'
            % (bid(), name, m, name, _vals(['ARG%d' % i for i in range(len(args))], args)))


def set_any(ctype, prop, component, value):
    return ('<block type="component_set_get" id="%s"><mutation component_type="%s" set_or_get="set" '
            'property_name="%s" is_generic="true"></mutation><field name="PROP">%s</field>'
            '<value name="COMPONENT">%s</value><value name="VALUE">%s</value></block>'
            % (bid(), ctype, prop, prop, component, value))


def get_any(ctype, prop, component):
    return ('<block type="component_set_get" id="%s"><mutation component_type="%s" set_or_get="get" '
            'property_name="%s" is_generic="true"></mutation><field name="PROP">%s</field>'
            '<value name="COMPONENT">%s</value></block>' % (bid(), ctype, prop, prop, component))


def call_any(ctype, method, component, *args):
    return ('<block type="component_method" id="%s"><mutation component_type="%s" method_name="%s" '
            'is_generic="true"></mutation><value name="COMPONENT">%s</value>%s</block>'
            % (bid(), ctype, method, component, _vals(['ARG%d' % i for i in range(len(args))], args)))


def open_screen(name, start=None):
    if start is None:
        return ('<block type="controls_openAnotherScreen" id="%s"><value name="SCREEN">%s</value></block>'
                % (bid(), text(name)))
    return ('<block type="controls_openAnotherScreenWithStartValue" id="%s"><value name="SCREENNAME">%s</value>'
            '<value name="STARTVALUE">%s</value></block>' % (bid(), text(name), start))


def start_value():
    return '<block type="controls_getStartValue" id="%s"></block>' % bid()


def close_screen():
    return '<block type="controls_closeScreen" id="%s"></block>' % bid()


def and_(a, b):
    return ('<block type="logic_operation" id="%s"><mutation items="2"></mutation><field name="OP">AND</field>%s</block>'
            % (bid(), _vals(['A', 'B'], [a, b])))


def or_(a, b):
    return ('<block type="logic_operation" id="%s"><mutation items="2"></mutation><field name="OP">OR</field>%s</block>'
            % (bid(), _vals(['A', 'B'], [a, b])))


def elif_(*pairs, els=None):
    """if/else if chain: elif_((cond, [stmts]), (cond, [stmts]), els=[stmts])."""
    m = '<mutation elseif="%d"%s></mutation>' % (len(pairs) - 1, ' else="1"' if els is not None else '')
    out = '<block type="controls_if" id="%s">%s' % (bid(), m)
    for i, (c, then) in enumerate(pairs):
        then = then if isinstance(then, (list, tuple)) else [then]
        out += '<value name="IF%d">%s</value><statement name="DO%d">%s</statement>' % (i, c, i, _stmts(then))
    if els is not None:
        els = els if isinstance(els, (list, tuple)) else [els]
        out += '<statement name="ELSE">%s</statement>' % _stmts(els)
    return out + '</block>'


def min_(a, b):
    return ('<block type="math_on_list" id="%s"><mutation items="2"></mutation><field name="OP">MIN</field>%s</block>'
            % (bid(), _vals(['NUM0', 'NUM1'], [a, b])))


def max_(a, b):
    return ('<block type="math_on_list" id="%s"><mutation items="2"></mutation><field name="OP">MAX</field>%s</block>'
            % (bid(), _vals(['NUM0', 'NUM1'], [a, b])))


def neg(v):
    return single('NEG', v)


def abs_(v):
    return single('ABS', v)


def list_replace(lst, index, item):
    return ('<block type="lists_replace_item" id="%s">%s</block>'
            % (bid(), _vals(['LIST', 'NUM', 'ITEM'], [lst, index, item])))


def local(names_values, *body):
    """local variables (initialize local ... in do)."""
    m = ''.join('<localname name="%s"></localname>' % n for n, _ in names_values)
    f = ''.join('<field name="VAR%d">%s</field>' % (i, n) for i, (n, _) in enumerate(names_values))
    v = ''.join('<value name="DECL%d">%s</value>' % (i, val) for i, (_, val) in enumerate(names_values))
    return ('<block type="local_declaration_statement" id="%s"><mutation>%s</mutation>%s%s'
            '<statement name="STACK">%s</statement></block>' % (bid(), m, f, v, _stmts(body)))


def color_num(argb):
    """A color as a number block, such as 0xFF4F46E5."""
    v = argb - (1 << 32) if argb >= (1 << 31) else argb
    return num(v)
