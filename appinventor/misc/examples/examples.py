# CapForge Studio examples. Each example: id (project name), category, icon, screen, blocks, strings used.
from dsl import *
from dsl import _stmts

H = 'HorizontalArrangement'
V = 'VerticalArrangement'
FILL = '-2'
BTN = dict(Shape='1', FontSize='16')


def btn(name, key, **kw):
    p = dict(BTN)
    p.update(kw)
    return C('Button', name, Text='{{%s}}' % key, **p)


def label(name, text='', **kw):
    return C('Label', name, Text=text, **kw)


EX = []


def ex(id_, cat, icon, comps, blocks, form=None):
    EX.append({'id': id_, 'cat': cat, 'icon': icon,
               'scm': screen(id_, comps, **(form or {})), 'bky': bky(*blocks, key=id_)})


# 1. Hello world
ex('HelloWorld', 'basics', 'waving_hand',
   [label('Label1', '{{tap}}', FontSize='22', Width=FILL, TextAlignment='1', HasMargins='True'),
    btn('Button1', 'sayHello', Width=FILL),
    C('TextToSpeech', 'TextToSpeech1')],
   [event('Button', 'Button1', 'Click',
          set_('Label', 'Label1', 'Text', T('hello')),
          call('TextToSpeech', 'TextToSpeech1', 'Speak', T('hello')))],
   dict(AlignHorizontal='3', AlignVertical='2'))

# 2. Counter
ex('Counter', 'basics', 'exposure_plus_1',
   [label('Label1', '0', FontSize='64', FontBold='True', Width=FILL, TextAlignment='1'),
    C(H, 'HorizontalArrangement1', btn('PlusButton', 'plusOne'), btn('ResetButton', 'reset'),
      AlignHorizontal='3', Width=FILL)],
   [gdecl('count', num(0)),
    event('Button', 'PlusButton', 'Click',
          gset('count', add(gget('count'), num(1))),
          set_('Label', 'Label1', 'Text', gget('count'))),
    event('Button', 'ResetButton', 'Click',
          gset('count', num(0)),
          set_('Label', 'Label1', 'Text', gget('count')))],
   dict(AlignHorizontal='3', AlignVertical='2'))

# 3. Calculator
def calc_op(name, expr):
    return event('Button', name, 'Click',
                 set_('Label', 'ResultLabel', 'Text', expr))
A = lambda: get('TextBox', 'NumberA', 'Text')
B = lambda: get('TextBox', 'NumberB', 'Text')
ex('Calculator', 'basics', 'calculate',
   [C('TextBox', 'NumberA', Hint='{{firstNumber}}', NumbersOnly='True', Width=FILL, FontSize='18'),
    C('TextBox', 'NumberB', Hint='{{secondNumber}}', NumbersOnly='True', Width=FILL, FontSize='18'),
    C(H, 'Operations', C('Button', 'AddButton', Text='+', FontSize='22', Width=FILL),
      C('Button', 'SubButton', Text='−', FontSize='22', Width=FILL),
      C('Button', 'MulButton', Text='×', FontSize='22', Width=FILL),
      C('Button', 'DivButton', Text='÷', FontSize='22', Width=FILL), Width=FILL),
    label('ResultLabel', '=', FontSize='32', FontBold='True', Width=FILL, TextAlignment='1')],
   [calc_op('AddButton', add(A(), B())),
    calc_op('SubButton', sub(A(), B())),
    calc_op('MulButton', mul(A(), B())),
    event('Button', 'DivButton', 'Click',
          if_(eq(B(), num(0)),
              set_('Label', 'ResultLabel', 'Text', T('divZero')),
              set_('Label', 'ResultLabel', 'Text', fmt(div(A(), B()), 4))))])

# 4. Temperature converter
ex('Temperature', 'basics', 'device_thermostat',
   [C('TextBox', 'ValueBox', Hint='{{temperature}}', NumbersOnly='True', Width=FILL, FontSize='18'),
    C(H, 'Buttons', btn('ToFButton', 'cToF', Width=FILL), btn('ToCButton', 'fToC', Width=FILL), Width=FILL),
    label('ResultLabel', '', FontSize='28', FontBold='True', Width=FILL, TextAlignment='1')],
   [event('Button', 'ToFButton', 'Click',
          set_('Label', 'ResultLabel', 'Text',
               join(fmt(add(mul(get('TextBox', 'ValueBox', 'Text'), num(1.8)), num(32)), 1), text(' °F')))),
    event('Button', 'ToCButton', 'Click',
          set_('Label', 'ResultLabel', 'Text',
               join(fmt(div(sub(get('TextBox', 'ValueBox', 'Text'), num(32)), num(1.8)), 1), text(' °C'))))])

# 5. BMI
ex('BodyMassIndex', 'basics', 'monitor_weight',
   [C('TextBox', 'WeightBox', Hint='{{weightKg}}', NumbersOnly='True', Width=FILL, FontSize='18'),
    C('TextBox', 'HeightBox', Hint='{{heightCm}}', NumbersOnly='True', Width=FILL, FontSize='18'),
    btn('CalcButton', 'calculate', Width=FILL),
    label('ResultLabel', '', FontSize='26', FontBold='True', Width=FILL, TextAlignment='1')],
   [event('Button', 'CalcButton', 'Click',
          if_(eq(get('TextBox', 'HeightBox', 'Text'), num(0)),
              call('Notifier', 'Notifier1', 'ShowAlert', T('fillBoth')),
              set_('Label', 'ResultLabel', 'Text',
                   join(T('bmiIs'), text(' '),
                        fmt(div(get('TextBox', 'WeightBox', 'Text'),
                                power(div(get('TextBox', 'HeightBox', 'Text'), num(100)), num(2))), 1)))))]
   , None)
EX[-1]['scm']['Properties']['$Components'].append(C('Notifier', 'Notifier1').json(9001))

# 6. To-do list
ex('ToDoList', 'data', 'checklist',
   [C(H, 'AddRow', C('TextBox', 'TaskBox', Hint='{{newTask}}', Width=FILL, FontSize='16'),
      btn('AddButton', 'add'), Width=FILL, AlignVertical='2'),
    label('HintLabel', '{{tapToRemove}}', FontSize='12'),
    C('ListView', 'TaskList', Width=FILL, Height=FILL),
    C('TinyDB', 'TinyDB1')],
   [gdecl('tasks', empty_list()),
    event('Form', 'Screen1', 'Initialize',
          gset('tasks', call('TinyDB', 'TinyDB1', 'GetValue', text('tasks'), empty_list())),
          set_('ListView', 'TaskList', 'Elements', gget('tasks'))),
    event('Button', 'AddButton', 'Click',
          if_(not_(is_empty(get('TextBox', 'TaskBox', 'Text'))),
              [list_add(gget('tasks'), get('TextBox', 'TaskBox', 'Text')),
               set_('TextBox', 'TaskBox', 'Text', text('')),
               set_('ListView', 'TaskList', 'Elements', gget('tasks')),
               call('TinyDB', 'TinyDB1', 'StoreValue', text('tasks'), gget('tasks'))])),
    event('ListView', 'TaskList', 'AfterPicking',
          list_remove(gget('tasks'), get('ListView', 'TaskList', 'SelectionIndex')),
          set_('ListView', 'TaskList', 'Elements', gget('tasks')),
          call('TinyDB', 'TinyDB1', 'StoreValue', text('tasks'), gget('tasks')))])

# 7. Notes
ex('Notes', 'data', 'sticky_note_2',
   [C('TextBox', 'NoteBox', MultiLine='True', Hint='{{writeHere}}', Width=FILL, Height=FILL, FontSize='16'),
    btn('SaveButton', 'save', Width=FILL),
    C('TinyDB', 'TinyDB1'), C('Notifier', 'Notifier1')],
   [event('Form', 'Screen1', 'Initialize',
          set_('TextBox', 'NoteBox', 'Text', call('TinyDB', 'TinyDB1', 'GetValue', text('note'), text('')))),
    event('Button', 'SaveButton', 'Click',
          call('TinyDB', 'TinyDB1', 'StoreValue', text('note'), get('TextBox', 'NoteBox', 'Text')),
          call('Notifier', 'Notifier1', 'ShowAlert', T('saved')))])

# 8. Dice
ex('Dice', 'games', 'casino',
   [label('DiceLabel', '1', FontSize='96', Width=FILL, TextAlignment='1'),
    btn('RollButton', 'roll', Width=FILL),
    C('Sound', 'Sound1')],
   [event('Button', 'RollButton', 'Click',
          set_('Label', 'DiceLabel', 'Text', rand(num(1), num(6))),
          call('Sound', 'Sound1', 'Vibrate', num(80)))],
   dict(AlignHorizontal='3', AlignVertical='2'))

# 9. Coin flip
ex('CoinFlip', 'games', 'toll',
   [label('ResultLabel', '?', FontSize='48', FontBold='True', Width=FILL, TextAlignment='1'),
    btn('FlipButton', 'flip', Width=FILL)],
   [event('Button', 'FlipButton', 'Click',
          set_('Label', 'ResultLabel', 'Text', choose(eq(rand(num(1), num(2)), num(1)), T('heads'), T('tails'))))],
   dict(AlignHorizontal='3', AlignVertical='2'))

# 10. True or false quiz
ex('Quiz', 'games', 'quiz',
   [label('QuestionLabel', '', FontSize='22', Width=FILL, TextAlignment='1', HasMargins='True'),
    C(H, 'Answers', btn('TrueButton', 'trueWord', Width=FILL, BackgroundColor='&HFF4CAF50'),
      btn('FalseButton', 'falseWord', Width=FILL, BackgroundColor='&HFFF44336'), Width=FILL),
    label('ScoreLabel', '', FontSize='18', Width=FILL, TextAlignment='1'),
    C('Notifier', 'Notifier1')],
   [gdecl('questions', make_list(T('q1'), T('q2'), T('q3'), T('q4'))),
    gdecl('answers', make_list(true(), false(), true(), false())),
    gdecl('index', num(1)),
    gdecl('score', num(0)),
    event('Form', 'Screen1', 'Initialize',
          set_('Label', 'QuestionLabel', 'Text', list_select(gget('questions'), gget('index')))),
    '<block type="procedures_defnoreturn" id="%s" x="20" y="900"><mutation><arg name="answer"></arg></mutation>'
    '<field name="NAME">check</field><field name="VAR0">answer</field><statement name="STACK">%s</statement></block>'
    % (bid(), _stmts([
        if_(eq(lget('answer'), list_select(gget('answers'), gget('index'))),
            [gset('score', add(gget('score'), num(1))),
             call('Notifier', 'Notifier1', 'ShowAlert', T('correct'))],
            call('Notifier', 'Notifier1', 'ShowAlert', T('wrong'))),
        set_('Label', 'ScoreLabel', 'Text', join(T('scoreWord'), text(': '), gget('score'))),
        if_(cmp('LT', gget('index'), list_length(gget('questions'))),
            [gset('index', add(gget('index'), num(1))),
             set_('Label', 'QuestionLabel', 'Text', list_select(gget('questions'), gget('index')))],
            [set_('Label', 'QuestionLabel', 'Text', T('finished')), gset('index', num(1)),
             gset('score', num(0))])])),
    event('Button', 'TrueButton', 'Click',
          '<block type="procedures_callnoreturn" id="%s"><mutation name="check"><arg name="answer"></arg></mutation>'
          '<field name="PROCNAME">check</field><value name="ARG0">%s</value></block>' % (bid(), true())),
    event('Button', 'FalseButton', 'Click',
          '<block type="procedures_callnoreturn" id="%s"><mutation name="check"><arg name="answer"></arg></mutation>'
          '<field name="PROCNAME">check</field><value name="ARG0">%s</value></block>' % (bid(), false()))])

# 11. Paint
ex('Paint', 'drawing', 'brush',
   [C(H, 'Colors', C('Button', 'RedButton', Text='{{red}}', BackgroundColor='&HFFF44336', TextColor='&HFFFFFFFF', Width=FILL),
      C('Button', 'BlueButton', Text='{{blue}}', BackgroundColor='&HFF2196F3', TextColor='&HFFFFFFFF', Width=FILL),
      C('Button', 'GreenButton', Text='{{green}}', BackgroundColor='&HFF4CAF50', TextColor='&HFFFFFFFF', Width=FILL),
      btn('ClearButton', 'clear', Width=FILL), Width=FILL),
    C('Canvas', 'Canvas1', Width=FILL, Height=FILL, LineWidth='6', PaintColor='&HFFF44336', BackgroundColor='&HFFFFFFFF')],
   [event('Canvas', 'Canvas1', 'Dragged',
          call('Canvas', 'Canvas1', 'DrawLine', lget('prevX'), lget('prevY'), lget('currentX'), lget('currentY'))),
    event('Button', 'RedButton', 'Click', set_('Canvas', 'Canvas1', 'PaintColor', color('#ff0000'))),
    event('Button', 'BlueButton', 'Click', set_('Canvas', 'Canvas1', 'PaintColor', color('#0000ff'))),
    event('Button', 'GreenButton', 'Click', set_('Canvas', 'Canvas1', 'PaintColor', color('#00ff00'))),
    event('Button', 'ClearButton', 'Click', call('Canvas', 'Canvas1', 'Clear'))])

# 12. Bouncing ball
ex('BouncingBall', 'drawing', 'sports_basketball',
   [C('Canvas', 'Canvas1', C('Ball', 'Ball1', X='60', Y='80', Radius='18', Heading='45', Speed='8', Interval='20',
                             PaintColor='&HFFFF5722'),
      Width=FILL, Height=FILL, BackgroundColor='&HFFE3F2FD'),
    btn('FasterButton', 'faster', Width=FILL)],
   [event('Ball', 'Ball1', 'EdgeReached', call('Ball', 'Ball1', 'Bounce', lget('edge'))),
    event('Button', 'FasterButton', 'Click',
          set_('Ball', 'Ball1', 'Speed', add(get('Ball', 'Ball1', 'Speed'), num(2))))])

# 13. Tilt ball
ex('TiltBall', 'sensors', 'screen_rotation_alt',
   [label('HintLabel', '{{tiltPhone}}', Width=FILL, TextAlignment='1'),
    C('Canvas', 'Canvas1', C('Ball', 'Ball1', X='140', Y='200', Radius='20', PaintColor='&HFF673AB7'),
      Width=FILL, Height=FILL, BackgroundColor='&HFFF3E5F5'),
    C('AccelerometerSensor', 'AccelerometerSensor1')],
   [event('AccelerometerSensor', 'AccelerometerSensor1', 'AccelerationChanged',
          call('Ball', 'Ball1', 'MoveTo',
               sub(get('Ball', 'Ball1', 'X'), mul(lget('xAccel'), num(2))),
               add(get('Ball', 'Ball1', 'Y'), mul(lget('yAccel'), num(2)))))])

# 14. Stopwatch
ex('Stopwatch', 'basics', 'timer',
   [label('TimeLabel', '0.0', FontSize='64', FontBold='True', Width=FILL, TextAlignment='1'),
    C(H, 'Buttons', btn('StartButton', 'start', Width=FILL), btn('StopButton', 'stop', Width=FILL),
      btn('ResetButton', 'reset', Width=FILL), Width=FILL),
    C('Clock', 'Clock1', TimerInterval='100', TimerEnabled='False')],
   [gdecl('tenths', num(0)),
    event('Clock', 'Clock1', 'Timer',
          gset('tenths', add(gget('tenths'), num(1))),
          set_('Label', 'TimeLabel', 'Text', fmt(div(gget('tenths'), num(10)), 1))),
    event('Button', 'StartButton', 'Click', set_('Clock', 'Clock1', 'TimerEnabled', true())),
    event('Button', 'StopButton', 'Click', set_('Clock', 'Clock1', 'TimerEnabled', false())),
    event('Button', 'ResetButton', 'Click', gset('tenths', num(0)),
          set_('Label', 'TimeLabel', 'Text', text('0.0')))],
   dict(AlignHorizontal='3', AlignVertical='2'))

# 15. Talk to me
ex('TalkToMe', 'media', 'record_voice_over',
   [C('TextBox', 'SpeechBox', Hint='{{typeSomething}}', Width=FILL, FontSize='18', MultiLine='True'),
    btn('SpeakButton', 'speak', Width=FILL),
    C('TextToSpeech', 'TextToSpeech1')],
   [event('Button', 'SpeakButton', 'Click',
          call('TextToSpeech', 'TextToSpeech1', 'Speak', get('TextBox', 'SpeechBox', 'Text')))])

# 16. Voice notes
ex('VoiceToText', 'media', 'mic',
   [btn('ListenButton', 'listen', Width=FILL),
    label('ResultLabel', '{{tapAndSpeak}}', FontSize='20', Width=FILL, HasMargins='True'),
    C('SpeechRecognizer', 'SpeechRecognizer1')],
   [event('Button', 'ListenButton', 'Click', call('SpeechRecognizer', 'SpeechRecognizer1', 'GetText')),
    event('SpeechRecognizer', 'SpeechRecognizer1', 'AfterGettingText',
          set_('Label', 'ResultLabel', 'Text', lget('result')))])

# 17. Compass
ex('Compass', 'sensors', 'explore',
   [label('AngleLabel', '0°', FontSize='64', FontBold='True', Width=FILL, TextAlignment='1'),
    label('HintLabel', '{{pointNorth}}', Width=FILL, TextAlignment='1'),
    C('OrientationSensor', 'OrientationSensor1')],
   [event('OrientationSensor', 'OrientationSensor1', 'OrientationChanged',
          set_('Label', 'AngleLabel', 'Text', join(round_(lget('azimuth')), text('°'))))],
   dict(AlignHorizontal='3', AlignVertical='2'))

# 18. GPS
ex('WhereAmI', 'sensors', 'my_location',
   [label('InfoLabel', '{{waitingGps}}', FontSize='20', Width=FILL, HasMargins='True'),
    C('LocationSensor', 'LocationSensor1', TimeInterval='5000')],
   [event('LocationSensor', 'LocationSensor1', 'LocationChanged',
          set_('Label', 'InfoLabel', 'Text',
               join(T('latitude'), text(': '), lget('latitude'), text('\\n'), T('longitude'), text(': '),
                    lget('longitude'))))])

# 19. Camera
ex('Photo', 'media', 'photo_camera',
   [btn('TakeButton', 'takePhoto', Width=FILL),
    C('Image', 'Photo', Width=FILL, Height=FILL, ScalePictureToFit='True'),
    C('Camera', 'Camera1')],
   [event('Button', 'TakeButton', 'Click', call('Camera', 'Camera1', 'TakePicture')),
    event('Camera', 'Camera1', 'AfterPicture', set_('Image', 'Photo', 'Picture', lget('image')))])

# 20. Mini browser
ex('MiniBrowser', 'web', 'public',
   [C(H, 'Bar', C('TextBox', 'UrlBox', Text='https://www.wikipedia.org', Width=FILL),
      btn('GoButton', 'go'), Width=FILL, AlignVertical='2'),
    C('WebViewer', 'WebViewer1', Width=FILL, Height=FILL, HomeUrl='https://www.wikipedia.org')],
   [event('Button', 'GoButton', 'Click',
          call('WebViewer', 'WebViewer1', 'GoToUrl', get('TextBox', 'UrlBox', 'Text')))])

# 21. Bluetooth robot controller
def send(cmd):
    return if_(get('BluetoothClient', 'BluetoothClient1', 'IsConnected'),
               call('BluetoothClient', 'BluetoothClient1', 'SendText', text(cmd)),
               call('Notifier', 'Notifier1', 'ShowAlert', T('connectFirst')))
DIR = dict(FontSize='28', Width='90', Height='70', Shape='1')
ex('BluetoothRobot', 'robots', 'smart_toy',
   [C(H, 'Top', C('ListPicker', 'ConnectPicker', Text='{{connect}}', Width=FILL, Shape='1'),
      btn('DisconnectButton', 'disconnect', Width=FILL), Width=FILL),
    label('StatusLabel', '{{notConnected}}', Width=FILL, TextAlignment='1', FontBold='True'),
    C(V, 'Pad',
      C('Button', 'ForwardButton', Text='▲', **DIR),
      C(H, 'Middle', C('Button', 'LeftButton', Text='◀', **DIR), C('Button', 'StopButton', Text='■', **DIR),
        C('Button', 'RightButton', Text='▶', **DIR)),
      C('Button', 'BackButton', Text='▼', **DIR),
      AlignHorizontal='3', Width=FILL),
    label('SpeedLabel', '{{speed}}', Width=FILL, TextAlignment='1'),
    C('Slider', 'SpeedSlider', MinValue='0', MaxValue='255', ThumbPosition='180', Width=FILL),
    label('HelpLabel', '{{robotHelp}}', FontSize='12', Width=FILL),
    C('BluetoothClient', 'BluetoothClient1'), C('Notifier', 'Notifier1')],
   [event('ListPicker', 'ConnectPicker', 'BeforePicking',
          set_('ListPicker', 'ConnectPicker', 'Elements', get('BluetoothClient', 'BluetoothClient1', 'AddressesAndNames'))),
    event('ListPicker', 'ConnectPicker', 'AfterPicking',
          if_(call('BluetoothClient', 'BluetoothClient1', 'Connect', get('ListPicker', 'ConnectPicker', 'Selection')),
              set_('Label', 'StatusLabel', 'Text', T('connected')),
              set_('Label', 'StatusLabel', 'Text', T('notConnected')))),
    event('Button', 'DisconnectButton', 'Click',
          call('BluetoothClient', 'BluetoothClient1', 'Disconnect'),
          set_('Label', 'StatusLabel', 'Text', T('notConnected'))),
    event('Button', 'ForwardButton', 'Click', send('F')),
    event('Button', 'BackButton', 'Click', send('B')),
    event('Button', 'LeftButton', 'Click', send('L')),
    event('Button', 'RightButton', 'Click', send('R')),
    event('Button', 'StopButton', 'Click', send('S')),
    event('Slider', 'SpeedSlider', 'PositionChanged',
          if_(get('BluetoothClient', 'BluetoothClient1', 'IsConnected'),
              call('BluetoothClient', 'BluetoothClient1', 'SendText',
                   join(text('V'), round_(lget('thumbPosition')), text('\\n')))))],
   dict(AlignHorizontal='3'))

# 22. Catch game
ex('CatchGame', 'games', 'sports_esports',
   [label('ScoreLabel', '0', FontSize='22', FontBold='True', Width=FILL, TextAlignment='1'),
    C('Canvas', 'Canvas1',
      C('Ball', 'Target', X='100', Y='0', Radius='14', Heading='270', Speed='6', Interval='30', PaintColor='&HFFFF9800'),
      C('Ball', 'Paddle', X='120', Y='380', Radius='26', PaintColor='&HFF3F51B5'),
      Width=FILL, Height=FILL, BackgroundColor='&HFFFFF8E1'),
    label('HintLabel', '{{dragToCatch}}', FontSize='12', Width=FILL, TextAlignment='1'),
    C('Notifier', 'Notifier1')],
   [gdecl('score', num(0)),
    event('Form', 'Screen1', 'Initialize',
          set_('Ball', 'Paddle', 'Y', sub(get('Canvas', 'Canvas1', 'Height'), num(60)))),
    event('Canvas', 'Canvas1', 'Dragged',
          set_('Ball', 'Paddle', 'X', sub(lget('currentX'), num(26)))),
    event('Ball', 'Target', 'CollidedWith',
          gset('score', add(gget('score'), num(1))),
          set_('Label', 'ScoreLabel', 'Text', gget('score')),
          set_('Ball', 'Target', 'Speed', add(get('Ball', 'Target', 'Speed'), num(0.5))),
          call('Ball', 'Target', 'MoveTo', rand(num(0), sub(get('Canvas', 'Canvas1', 'Width'), num(30))), num(0))),
    event('Ball', 'Target', 'EdgeReached',
          if_(eq(lget('edge'), num(-1)),
              [call('Notifier', 'Notifier1', 'ShowAlert', join(T('gameOver'), text(' '), gget('score'))),
               gset('score', num(0)),
               set_('Label', 'ScoreLabel', 'Text', gget('score')),
               set_('Ball', 'Target', 'Speed', num(6)),
               call('Ball', 'Target', 'MoveTo', rand(num(0), sub(get('Canvas', 'Canvas1', 'Width'), num(30))), num(0))],
              call('Ball', 'Target', 'Bounce', lget('edge'))))])

# 23. Password generator
CHARS = 'ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789!@#$%&*'
ex('PasswordGenerator', 'basics', 'password',
   [label('LengthLabel', '{{length}}: 12', Width=FILL),
    C('Slider', 'LengthSlider', MinValue='6', MaxValue='32', ThumbPosition='12', Width=FILL),
    btn('GenerateButton', 'generate', Width=FILL),
    C('TextBox', 'PasswordBox', Width=FILL, FontSize='20', FontTypeface='3')],
   [gdecl('chars', text(CHARS)),
    event('Slider', 'LengthSlider', 'PositionChanged',
          set_('Label', 'LengthLabel', 'Text', join(T('length'), text(': '), round_(lget('thumbPosition'))))),
    event('Button', 'GenerateButton', 'Click',
          set_('TextBox', 'PasswordBox', 'Text', text('')),
          for_range('i', num(1), round_(get('Slider', 'LengthSlider', 'ThumbPosition')),
                    set_('TextBox', 'PasswordBox', 'Text',
                         join(get('TextBox', 'PasswordBox', 'Text'),
                              segment(gget('chars'), rand(num(1), text_length(gget('chars'))), num(1))))))])

# 24. Times table
ex('TimesTable', 'basics', 'grid_on',
   [C(H, 'Row', C('TextBox', 'NumberBox', Hint='{{number}}', NumbersOnly='True', Width=FILL, FontSize='18'),
      btn('ShowButton', 'show'), Width=FILL, AlignVertical='2'),
    C('ListView', 'TableList', Width=FILL, Height=FILL, FontSize='20')],
   [event('Button', 'ShowButton', 'Click',
          '<block type="local_declaration_statement" id="%s"><mutation><localname name="rows"></localname></mutation>'
          '<field name="VAR0">rows</field><value name="DECL0">%s</value><statement name="STACK">%s</statement></block>'
          % (bid(), empty_list(), _stmts([
              for_range('i', num(1), num(10),
                        list_add(lget('rows'),
                                 join(get('TextBox', 'NumberBox', 'Text'), text(' × '), lget('i'), text(' = '),
                                      mul(get('TextBox', 'NumberBox', 'Text'), lget('i'))))),
              set_('ListView', 'TableList', 'Elements', lget('rows'))])))])

# 25. Map marker
ex('MapMarker', 'web', 'map',
   [label('InfoLabel', '{{longPressMap}}', Width=FILL, HasMargins='True'),
    C('Map', 'Map1', C('Marker', 'Marker1', Latitude='-5.0892', Longitude='-42.8019'),
      Width=FILL, Height=FILL, CenterFromString='-5.0892, -42.8019', ZoomLevel='13', ShowZoom='True')],
   [event('Map', 'Map1', 'LongPressAtPoint',
          call('Marker', 'Marker1', 'SetLocation', lget('latitude'), lget('longitude')),
          set_('Label', 'InfoLabel', 'Text', join(fmt(lget('latitude'), 5), text(', '), fmt(lget('longitude'), 5))))])

# 26. Dialogs
ex('Dialogs', 'basics', 'chat_bubble',
   [btn('AlertButton', 'showAlert', Width=FILL),
    btn('ChooseButton', 'askQuestion', Width=FILL),
    btn('TextButton', 'askName', Width=FILL),
    label('AnswerLabel', '', FontSize='20', Width=FILL, TextAlignment='1', HasMargins='True'),
    C('Notifier', 'Notifier1')],
   [event('Button', 'AlertButton', 'Click', call('Notifier', 'Notifier1', 'ShowAlert', T('hello'))),
    event('Button', 'ChooseButton', 'Click',
          call('Notifier', 'Notifier1', 'ShowChooseDialog', T('likeApp'), T('question'), T('yes'), T('no'), true())),
    event('Button', 'TextButton', 'Click',
          call('Notifier', 'Notifier1', 'ShowTextDialog', T('whatName'), T('question'), true())),
    event('Notifier', 'Notifier1', 'AfterChoosing', set_('Label', 'AnswerLabel', 'Text', lget('choice'))),
    event('Notifier', 'Notifier1', 'AfterTextInput',
          set_('Label', 'AnswerLabel', 'Text', join(T('hello'), text(' '), lget('response'))))])

# 27. Physics playground (PhysicsWorld)
PW = ('PhysicsWorld', 'PhysicsWorld1')
ex('PhysicsPlayground', 'drawing', 'bubble_chart',
   [label('HintLabel', '{{tapToJump}}', Width=FILL, TextAlignment='1', HasMargins='True'),
    C('Canvas', 'Canvas1',
      C('Ball', 'Player', X='60', Y='40', Radius='22', PaintColor='&HFF3B6CF6'),
      C('Ball', 'BigBall', X='200', Y='10', Radius='32', PaintColor='&HFFFF9800'),
      C('Ball', 'BouncyBall', X='140', Y='0', Radius='14', PaintColor='&HFFE91E63'),
      Width=FILL, Height=FILL, BackgroundColor='&HFFE8F5E9'),
    btn('DropButton', 'dropAgain', Width=FILL),
    C('PhysicsWorld', 'PhysicsWorld1', GravityY='9.8')],
   [gdecl('hits', num(0)),
    event('Form', 'Screen1', 'Initialize',
          call(*PW, 'AddBody', comp('Ball', 'Player'), text('dynamic')),
          call(*PW, 'AddBody', comp('Ball', 'BigBall'), text('dynamic')),
          call(*PW, 'AddBody', comp('Ball', 'BouncyBall'), text('dynamic')),
          call(*PW, 'SetMass', comp('Ball', 'BigBall'), num(3)),
          call(*PW, 'SetBounciness', comp('Ball', 'BouncyBall'), num(0.85))),
    event('Canvas', 'Canvas1', 'Touched',
          if_(call(*PW, 'IsOnGround', comp('Ball', 'Player')),
              [call(*PW, 'ApplyImpulse', comp('Ball', 'Player'),
                    mul(sub(lget('x'), get('Ball', 'Player', 'X')), num(2)), num(-450))])),
    event(*PW, 'Collision',
          gset('hits', add(gget('hits'), num(1))),
          set_('Label', 'HintLabel', 'Text', join(T('collisions'), text(' '), gget('hits')))),
    event('Button', 'DropButton', 'Click',
          call('Ball', 'Player', 'MoveTo', num(60), num(20)),
          call('Ball', 'BigBall', 'MoveTo', rand(num(20), num(200)), num(0)),
          call('Ball', 'BouncyBall', 'MoveTo', rand(num(20), num(240)), num(0)),
          call(*PW, 'SetVelocity', comp('Ball', 'Player'), num(0), num(0)),
          call(*PW, 'SetVelocity', comp('Ball', 'BigBall'), num(0), num(0)),
          call(*PW, 'SetVelocity', comp('Ball', 'BouncyBall'), num(0), num(0)))])

# 28-31. In App Billing: the four ways to sell in an app. Products are created in the
# Google Play Console with these IDs; purchases work in the app installed from Google Play.
BILL = ('InAppBilling', 'InAppBilling1')
NOTE = lambda key: call('Notifier', 'Notifier1', 'ShowAlert', T(key))
ERR = event(*BILL, 'BillingError',
            call('Notifier', 'Notifier1', 'ShowAlert', join(T('billingError'), text(' '), lget('message'))))
CANCELED = event(*BILL, 'PurchaseCanceled', NOTE('purchaseCanceled'))
PENDING = event(*BILL, 'PurchasePending', NOTE('purchasePending'))
HELP = lambda: label('HelpLabel', '{{billingHelp}}', FontSize='12', Width=FILL, HasMargins='True')
BIG = dict(FontSize='24', FontBold='True', Width=FILL, TextAlignment='1', HasMargins='True')


def owns(var, product, *then):
    """In a loop over purchases: runs then when var is a paid purchase of product."""
    return if_(eq(lookup('ProductId', lget(var)), text(product)),
               if_(eq(lookup('State', lget(var)), text('purchased')), list(then)))


# 28. One-time purchase that stays (full version, remove ads)
def unlock():
    return [call('TinyDB', 'TinyDB1', 'StoreValue', text('fullVersion'), true()),
            set_('Label', 'StatusLabel', 'Text', T('fullVersionOn')),
            set_('Button', 'BuyButton', 'Enabled', false())]
ex('FullVersion', 'payments', 'workspace_premium',
   [label('StatusLabel', '{{freeVersion}}', **BIG),
    btn('BuyButton', 'buyFullVersion', Width=FILL),
    btn('RestoreButton', 'restorePurchases', Width=FILL),
    HELP(), C(*BILL), C('TinyDB', 'TinyDB1'), C('Notifier', 'Notifier1')],
   [event('Form', 'Screen1', 'Initialize',
          if_(call('TinyDB', 'TinyDB1', 'GetValue', text('fullVersion'), false()), unlock()),
          call(*BILL, 'Connect')),
    event(*BILL, 'Connected', call(*BILL, 'RestorePurchases')),
    event('Button', 'BuyButton', 'Click', call(*BILL, 'Buy', text('full_version'))),
    event('Button', 'RestoreButton', 'Click', call(*BILL, 'RestorePurchases')),
    event(*BILL, 'PurchaseCompleted', if_(eq(lget('productId'), text('full_version')), unlock())),
    event(*BILL, 'PurchasesReceived',
          for_each('purchase', lget('purchases'), owns('purchase', 'full_version', *unlock()))),
    PENDING, CANCELED, ERR],
   dict(AlignHorizontal='3'))

# 29. Consumable purchase (coins, lives): consume it so it can be bought again
ex('CoinShop', 'payments', 'paid',
   [label('CoinsLabel', '0', FontSize='56', FontBold='True', Width=FILL, TextAlignment='1'),
    label('CoinsCaption', '{{coins}}', Width=FILL, TextAlignment='1'),
    btn('BuyButton', 'buyCoins', Width=FILL),
    HELP(), C(*BILL), C('TinyDB', 'TinyDB1'), C('Notifier', 'Notifier1')],
   [gdecl('coins', num(0)),
    event('Form', 'Screen1', 'Initialize',
          gset('coins', call('TinyDB', 'TinyDB1', 'GetValue', text('coins'), num(0))),
          set_('Label', 'CoinsLabel', 'Text', gget('coins')),
          call(*BILL, 'Connect')),
    event(*BILL, 'Connected',
          call(*BILL, 'QueryProducts', make_list(text('coins_100'))),
          call(*BILL, 'RestorePurchases')),
    event(*BILL, 'ProductsReceived',
          for_each('product', lget('products'),
                   set_('Button', 'BuyButton', 'Text',
                        join(T('buyCoins'), text(' · '), lookup('Price', lget('product')))))),
    event('Button', 'BuyButton', 'Click', call(*BILL, 'Buy', text('coins_100'))),
    event(*BILL, 'PurchaseCompleted',
          if_(eq(lget('productId'), text('coins_100')),
              call(*BILL, 'Consume', lookup('PurchaseToken', lget('purchase'))))),
    # A purchase that was paid but not consumed yet (the app closed in the middle).
    event(*BILL, 'PurchasesReceived',
          for_each('purchase', lget('purchases'),
                   owns('purchase', 'coins_100',
                        call(*BILL, 'Consume', lookup('PurchaseToken', lget('purchase')))))),
    # The coins are given once Google Play confirms the consumption.
    event(*BILL, 'PurchaseConsumed',
          gset('coins', add(gget('coins'), num(100))),
          call('TinyDB', 'TinyDB1', 'StoreValue', text('coins'), gget('coins')),
          set_('Label', 'CoinsLabel', 'Text', gget('coins')),
          NOTE('coinsAdded')),
    PENDING, CANCELED, ERR],
   dict(AlignHorizontal='3'))

# 30. Subscription with a monthly and a yearly plan
def plan_button(button, plan, key):
    return if_(eq(lookup('BasePlanId', lget('offer')), text(plan)),
               set_('Button', button, 'Text', join(T(key), text(' · '), lookup('Price', lget('offer')))))
ex('PremiumSubscription', 'payments', 'card_membership',
   [label('StatusLabel', '{{premiumOff}}', **BIG),
    btn('MonthlyButton', 'subscribeMonthly', Width=FILL),
    btn('YearlyButton', 'subscribeYearly', Width=FILL),
    btn('ManageButton', 'manageSubscription', Width=FILL),
    HELP(), C(*BILL), C('Notifier', 'Notifier1')],
   [event('Form', 'Screen1', 'Initialize', call(*BILL, 'Connect')),
    event(*BILL, 'Connected',
          call(*BILL, 'QuerySubscriptions', make_list(text('premium'))),
          call(*BILL, 'RestorePurchases')),
    event(*BILL, 'ProductsReceived',
          for_each('product', lget('products'),
                   for_each('offer', lookup('Offers', lget('product'), empty_list()),
                            plan_button('MonthlyButton', 'monthly', 'subscribeMonthly'),
                            plan_button('YearlyButton', 'yearly', 'subscribeYearly')))),
    event('Button', 'MonthlyButton', 'Click', call(*BILL, 'Subscribe', text('premium'), text('monthly'))),
    event('Button', 'YearlyButton', 'Click', call(*BILL, 'Subscribe', text('premium'), text('yearly'))),
    event('Button', 'ManageButton', 'Click', call(*BILL, 'OpenSubscriptionManagement', text('premium'))),
    event(*BILL, 'PurchaseCompleted',
          if_(eq(lget('productId'), text('premium')), set_('Label', 'StatusLabel', 'Text', T('premiumOn')))),
    # Only an active subscription comes back here, so an expired one turns Premium off.
    event(*BILL, 'PurchasesReceived',
          set_('Label', 'StatusLabel', 'Text', T('premiumOff')),
          for_each('purchase', lget('purchases'),
                   owns('purchase', 'premium', set_('Label', 'StatusLabel', 'Text', T('premiumOn'))))),
    PENDING, CANCELED, ERR],
   dict(AlignHorizontal='3'))

# 31. Restore purchases and acknowledge them by hand (AutoAcknowledge off)
ex('PurchaseHistory', 'payments', 'receipt_long',
   [btn('BuyButton', 'buyFullVersion', Width=FILL),
    btn('RestoreButton', 'restorePurchases', Width=FILL),
    C('ListView', 'PurchasesList', Width=FILL, Height=FILL),
    HELP(), C(*BILL, AutoAcknowledge='False'), C('Notifier', 'Notifier1')],
   [gdecl('rows', empty_list()),
    event('Form', 'Screen1', 'Initialize', call(*BILL, 'Connect')),
    event(*BILL, 'Connected', call(*BILL, 'RestorePurchases')),
    event('Button', 'BuyButton', 'Click', call(*BILL, 'Buy', text('full_version'))),
    event('Button', 'RestoreButton', 'Click', call(*BILL, 'RestorePurchases')),
    event(*BILL, 'PurchaseCompleted',
          call(*BILL, 'Acknowledge', lookup('PurchaseToken', lget('purchase'))),
          call(*BILL, 'RestorePurchases')),
    event(*BILL, 'PurchasesReceived',
          gset('rows', empty_list()),
          for_each('purchase', lget('purchases'),
                   list_add(gget('rows'), join(lookup('ProductId', lget('purchase')), text(' · '),
                                               lookup('State', lget('purchase')))),
                   if_(eq(lookup('State', lget('purchase')), text('purchased')),
                       if_(not_(lookup('Acknowledged', lget('purchase'), false())),
                           call(*BILL, 'Acknowledge', lookup('PurchaseToken', lget('purchase')))))),
          if_(cmp('EQ', list_length(gget('rows')), num(0)),
              set_('ListView', 'PurchasesList', 'Elements', make_list(T('noPurchases'))),
              set_('ListView', 'PurchasesList', 'Elements', gget('rows')))),
    event(*BILL, 'PurchaseAcknowledged', NOTE('acknowledged')),
    PENDING, CANCELED, ERR])

# ---- CapForge Studio components (menus, charts, vision, data science, layout and more) ----
SHOW = lambda key, *rest: set_('Label', 'ChoiceLabel', 'Text', join(T(key), text(' '), *rest))


# 32. Every menu: tabs, options, side menu, dropdown, popup and bottom sheet
ex('MenusTour', 'menus', 'menu',
   [C('MenuBar', 'TabsMenu', ItemsFromString='{{menuTabs}}', Style='Tabs', Width=FILL),
    C('OptionsMenu', 'OptionsMenu1', ItemsFromString='{{menuOptions}}'),
    C('SideMenu', 'SideMenu1', ItemsFromString='{{menuSide}}', Title='{{title}}'),
    label('ChoiceLabel', '{{pickAMenu}}', FontSize='18', Width=FILL, TextAlignment='1', HasMargins='True'),
    C('DropdownMenu', 'SortMenu', ItemsFromString='{{menuSort}}', Text='{{sortBy}}', Width=FILL),
    btn('SideButton', 'openSideMenu', Width=FILL),
    btn('PopupButton', 'showPopup', Width=FILL),
    btn('SheetButton', 'showSheet', Width=FILL),
    C('PopupMenu', 'PopupMenu1', ItemsFromString='{{menuPopup}}'),
    C('BottomSheetMenu', 'ShareSheet', ItemsFromString='{{menuShare}}', Title='{{shareWith}}')],
   [event('MenuBar', 'TabsMenu', 'ItemSelected', SHOW('tabChosen', lget('item'))),
    event('OptionsMenu', 'OptionsMenu1', 'ItemSelected', SHOW('optionChosen', lget('item'))),
    event('SideMenu', 'SideMenu1', 'ItemSelected', SHOW('sideChosen', lget('item'))),
    event('DropdownMenu', 'SortMenu', 'ItemSelected', SHOW('sortChosen', lget('item'))),
    event('PopupMenu', 'PopupMenu1', 'ItemSelected', SHOW('popupChosen', lget('item'))),
    event('BottomSheetMenu', 'ShareSheet', 'ItemSelected', SHOW('sheetChosen', lget('item'))),
    event('Button', 'SideButton', 'Click', call('SideMenu', 'SideMenu1', 'Open')),
    event('Button', 'PopupButton', 'Click', call('PopupMenu', 'PopupMenu1', 'Show', comp('Button', 'PopupButton'))),
    event('Button', 'SheetButton', 'Click', call('BottomSheetMenu', 'ShareSheet', 'Show'))])

# 33. A sales dashboard like Power BI: KPI card, columns and a donut
DASH = 'DashboardChart'
MONTHS = lambda: make_list(*[T('m%d' % i) for i in range(1, 7)])
ex('SalesDashboard', 'charts', 'monitoring',
   [C(DASH, 'TotalCard', ChartType='KPI', Title='{{revenue}}', Prefix='$', Height='150', Width=FILL),
    C(DASH, 'SalesChart', ChartType='Column', Title='{{salesByMonth}}', Palette='PowerBI', Width=FILL),
    C(DASH, 'ChannelChart', ChartType='Donut', Title='{{salesByChannel}}', Palette='PowerBI', Width=FILL),
    label('ChoiceLabel', '{{tapABar}}', Width=FILL, TextAlignment='1', HasMargins='True'),
    btn('AddButton', 'addMonth', Width=FILL)],
   [gdecl('month', num(6)),
    event('Form', 'Screen1', 'Initialize',
          call(DASH, 'SalesChart', 'SetLabels', MONTHS()),
          call(DASH, 'SalesChart', 'AddSeries', T('online'),
               make_list(num(120), num(150), num(170), num(160), num(210), num(240))),
          call(DASH, 'SalesChart', 'AddSeries', T('store'),
               make_list(num(90), num(95), num(110), num(105), num(120), num(130))),
          call(DASH, 'ChannelChart', 'SetData', make_list(T('online'), T('store')),
               make_list(num(1050), num(650))),
          call(DASH, 'TotalCard', 'SetKPI', num(1700), T('revenue'), num(12.5))),
    event(DASH, 'SalesChart', 'ItemClick',
          SHOW('chosenBar', lget('label'), text(' · '), lget('series'), text(': '), lget('value'))),
    event('Button', 'AddButton', 'Click',
          gset('month', add(gget('month'), num(1))),
          call(DASH, 'SalesChart', 'AddPoint', join(T('month'), text(' '), gget('month')),
               make_list(rand(num(150), num(300)), rand(num(90), num(160)))),
          call(DASH, 'SalesChart', 'KeepLast', num(6)))])

# 34. Forecast with DataScience: line of best fit and anomalies, shown on a dashboard
REG = ('Regression', 'Regression1')
XS = lambda: make_list(*[num(i) for i in range(1, 9)])
ex('SalesForecast', 'charts', 'trending_up',
   [C(DASH, 'TrendChart', ChartType='Line', Title='{{salesByMonth}}', Palette='Ocean', Width=FILL),
    C(DASH, 'NextCard', ChartType='KPI', Title='{{nextMonth}}', Height='150', Width=FILL),
    label('ChoiceLabel', '', Width=FILL, HasMargins='True'),
    C('Regression', 'Regression1'), C('AnomalyDetection', 'AnomalyDetection1')],
   [gdecl('sales', make_list(*[num(v) for v in (120, 132, 128, 145, 300, 158, 166, 171)])),
    event('Form', 'Screen1', 'Initialize',
          call(DASH, 'TrendChart', 'SetData', make_list(*[join(T('month'), text(' %d' % i)) for i in range(1, 9)]),
               gget('sales')),
          call(DASH, 'NextCard', 'SetKPI',
               round_(add(mul(call(*REG, 'CalculateLineOfBestFitValue', XS(), gget('sales'), opt('LOBFValues', 'Slope')),
                              num(9)),
                          call(*REG, 'CalculateLineOfBestFitValue', XS(), gget('sales'), opt('LOBFValues', 'Yintercept')))),
               T('forecast'), num(0)),
          SHOW('anomalies', list_length(call('AnomalyDetection', 'AnomalyDetection1', 'DetectAnomalies',
                                             gget('sales'), num(2)))))])

# 35. Computer vision feeding a chart: label a photo and chart what was seen
ex('VisionChart', 'vision', 'image_search',
   [C('ImagePicker', 'PhotoPicker', Text='{{pickPhoto}}', Shape='1', Width=FILL),
    C('Image', 'Photo', Height='200', Width=FILL, ScalePictureToFit='True'),
    C(DASH, 'LabelsChart', ChartType='Bar', Title='{{whatISee}}', Decimals='2', Maximum='1',
      EmptyText='{{pickPhoto}}', Palette='Vivid', Width=FILL),
    C('ImageLabeler', 'ImageLabeler1', MaxResults='5'), C('Notifier', 'Notifier1')],
   [event('ImagePicker', 'PhotoPicker', 'AfterPicking',
          set_('Image', 'Photo', 'Picture', get('ImagePicker', 'PhotoPicker', 'Selection')),
          call('ImageLabeler', 'ImageLabeler1', 'Label', get('ImagePicker', 'PhotoPicker', 'Selection'))),
    event('ImageLabeler', 'ImageLabeler1', 'LabelsReceived',
          call(DASH, 'LabelsChart', 'SetData', lget('labels'), lget('confidences'))),
    event('ImageLabeler', 'ImageLabeler1', 'ErrorOccurred',
          call('Notifier', 'Notifier1', 'ShowAlert', lget('message')))])

# 36. Read the text in a photo and speak it
ex('TextReader', 'vision', 'document_scanner',
   [C('ImagePicker', 'PhotoPicker', Text='{{pickPhoto}}', Shape='1', Width=FILL),
    C('TextBox', 'TextFound', MultiLine='True', Height='240', Width=FILL, Hint='{{textAppearsHere}}'),
    btn('SpeakButton', 'speak', Width=FILL),
    C('TextRecognizer', 'TextRecognizer1'), C('TextToSpeech', 'TextToSpeech1'), C('Notifier', 'Notifier1')],
   [event('ImagePicker', 'PhotoPicker', 'AfterPicking',
          call('TextRecognizer', 'TextRecognizer1', 'Recognize', get('ImagePicker', 'PhotoPicker', 'Selection'))),
    event('TextRecognizer', 'TextRecognizer1', 'TextRecognized', set_('TextBox', 'TextFound', 'Text', lget('text'))),
    event('TextRecognizer', 'TextRecognizer1', 'ErrorOccurred',
          call('Notifier', 'Notifier1', 'ShowAlert', lget('message'))),
    event('Button', 'SpeakButton', 'Click',
          call('TextToSpeech', 'TextToSpeech1', 'Speak', get('TextBox', 'TextFound', 'Text')))])

# 37. PDF reader with page buttons
PDF = ('PdfViewer', 'PdfViewer1')
ex('PdfReader', 'media', 'picture_as_pdf',
   [C('PdfViewer', 'PdfViewer1', Source='https://www.w3.org/WAI/ER/tests/xhtml/testfiles/resources/pdf/dummy.pdf',
      Width=FILL, Height=FILL),
    C(H, 'Pager', btn('PrevButton', 'previous'),
      label('PageLabel', '', Width=FILL, TextAlignment='1'),
      btn('NextButton', 'next'), Width=FILL, AlignVertical='2')],
   [gdecl('pages', num(0)),
    event('PdfViewer', 'PdfViewer1', 'DocumentLoaded', gset('pages', lget('pageCount'))),
    event('PdfViewer', 'PdfViewer1', 'PageChanged',
          set_('Label', 'PageLabel', 'Text', join(lget('page'), text(' / '), gget('pages')))),
    event('Button', 'PrevButton', 'Click', call(*PDF, 'PreviousPage')),
    event('Button', 'NextButton', 'Click', call(*PDF, 'NextPage'))])

# 38. Make buttons while the app runs with DynamicComponents
DYN = ('DynamicComponents', 'DynamicComponents1')
ex('DynamicButtons', 'basics', 'dashboard_customize',
   [C(H, 'Toolbar', btn('AddButton', 'addButton', Width=FILL), btn('ClearButton', 'clear', Width=FILL), Width=FILL),
    label('ChoiceLabel', '{{tapNewButton}}', Width=FILL, TextAlignment='1', HasMargins='True'),
    C('VerticalScrollArrangement', 'ButtonsBox', Width=FILL, Height=FILL),
    C('DynamicComponents', 'DynamicComponents1', IncludeComponents='Button')],
   [gdecl('count', num(0)), gdecl('lastButton', text('')),
    event('Button', 'AddButton', 'Click',
          gset('count', add(gget('count'), num(1))),
          gset('lastButton', call(*DYN, 'Create', comp('VerticalScrollArrangement', 'ButtonsBox'), text('Button'),
                                  join(text('item'), gget('count')),
               dict_(('Text', join(T('button'), text(' '), gget('count'))), ('Width', text('fill')),
                     ('BackgroundColor', num(-11751600)), ('TextColor', num(-1)), ('FontSize', num(18)))))),
    event('Button', 'ClearButton', 'Click',
          call(*DYN, 'RemoveAll'), gset('count', num(0))),
    event_any('Button', 'Click',
              if_(call(*DYN, 'Exists', call(*DYN, 'GetId', lget('component'))),
                  SHOW('youTapped', call(*DYN, 'GetProperty', lget('component'), text('Text')))))])

# 39. Video cards: YouTube player inside a CardView
YT = ('YouTubePlayer', 'YouTubePlayer1')
ex('VideoCards', 'media', 'smart_display',
   [C('CardView', 'PlayerCard',
      C('YouTubePlayer', 'YouTubePlayer1', VideoId='aqz-KE-bpKQ', Width=FILL, Height='220'),
      label('VideoTitle', '{{videoOne}}', FontBold='True', FontSize='18', Width=FILL, HasMargins='True'),
      Width=FILL, CornerRadius='16', Elevation='6', Padding='8'),
    C(H, 'Choices', btn('OneButton', 'videoOne', Width=FILL), btn('TwoButton', 'videoTwo', Width=FILL), Width=FILL),
    C(H, 'Controls', btn('PlayButton', 'play', Width=FILL), btn('PauseButton', 'pause', Width=FILL), Width=FILL)],
   [event('Button', 'OneButton', 'Click', call(*YT, 'LoadVideo', text('aqz-KE-bpKQ')),
          set_('Label', 'VideoTitle', 'Text', T('videoOne'))),
    event('Button', 'TwoButton', 'Click', call(*YT, 'LoadVideo', text('eRsGyueVLvQ')),
          set_('Label', 'VideoTitle', 'Text', T('videoTwo'))),
    event('Button', 'PlayButton', 'Click', call(*YT, 'Play')),
    event('Button', 'PauseButton', 'Click', call(*YT, 'Pause'))])

# 40. Map styles: light, dark, satellite and more
ex('MapStyles', 'web', 'layers',
   [C('DropdownMenu', 'StyleMenu', ItemsFromString='Light,Dark,Voyager,Topographic,Satellite,Humanitarian',
      Text='{{mapStyle}}', Width=FILL),
    C('Map', 'Map1', Width=FILL, Height=FILL, CenterFromString='-5.0892, -42.8019', ZoomLevel='13',
      ShowZoom='True', TileStyle='Voyager'),
    label('CreditLabel', '{{tileCredits}}', FontSize='11', Width=FILL, HasMargins='True')],
   [event('DropdownMenu', 'StyleMenu', 'ItemSelected', set_('Map', 'Map1', 'TileStyle', lget('item')))])

# 41. Translate the whole app with AppTranslator
TR = ('AppTranslator', 'AppTranslator1')
def tr3(comp_type, inst, en, es, pt):
    return [call(*TR, 'AddTranslation', text(lang), get(comp_type, inst, 'Text'), text(v))
            for lang, v in (('en', en), ('es', es), ('pt', pt))]
ex('TranslateMyApp', 'basics', 'translate',
   [label('GreetingLabel', '{{goodMorning}}', FontSize='28', FontBold='True', Width=FILL, TextAlignment='1',
          HasMargins='True'),
    label('InfoLabel', '{{translateInfo}}', Width=FILL, TextAlignment='1', HasMargins='True'),
    C(H, 'Languages', C('Button', 'EnglishButton', Text='English', Width=FILL),
      C('Button', 'SpanishButton', Text='Español', Width=FILL),
      C('Button', 'PortugueseButton', Text='Português', Width=FILL), Width=FILL),
    btn('OriginalButton', 'original', Width=FILL),
    C('AppTranslator', 'AppTranslator1', DefaultLanguage='original', FollowDeviceLanguage='False')],
   [event('Form', 'Screen1', 'Initialize',
          *tr3('Label', 'GreetingLabel', 'Good morning!', '¡Buenos días!', 'Bom dia!'),
          *tr3('Label', 'InfoLabel', 'Every text on this screen changes language.',
               'Todos los textos de esta pantalla cambian de idioma.',
               'Todos os textos desta tela mudam de idioma.'),
          *tr3('Button', 'OriginalButton', 'Original', 'Original', 'Original')),
    event('Button', 'EnglishButton', 'Click', call(*TR, 'SetLanguage', text('en'))),
    event('Button', 'SpanishButton', 'Click', call(*TR, 'SetLanguage', text('es'))),
    event('Button', 'PortugueseButton', 'Click', call(*TR, 'SetLanguage', text('pt'))),
    event('Button', 'OriginalButton', 'Click', call(*TR, 'SetLanguage', text('original')))])

# 42. A floating stopwatch that stays on top of other apps
FW = ('FloatingWindow', 'FloatingWindow1')
ex('FloatingTimer', 'basics', 'picture_in_picture',
   [C(V, 'TimerBox',
      label('TimeLabel', '0', FontSize='40', FontBold='True', TextColor='&HFFFFFFFF', Width=FILL, TextAlignment='1'),
      btn('StartButton', 'start', Width=FILL),
      BackgroundColor='&HFF1E293B', Width='220', AlignHorizontal='3'),
    btn('FloatButton', 'floatIt', Width=FILL),
    btn('DockButton', 'dockIt', Width=FILL),
    label('HelpLabel', '{{floatingHelp}}', FontSize='12', Width=FILL, HasMargins='True'),
    C('FloatingWindow', 'FloatingWindow1'),
    C('Clock', 'Clock1', TimerEnabled='False', TimerInterval='1000')],
   [gdecl('seconds', num(0)),
    event('Button', 'FloatButton', 'Click', call(*FW, 'FloatComponent', comp(V, 'TimerBox'), num(40), num(200),
                                                 num(0), num(0))),
    event('Button', 'DockButton', 'Click', call(*FW, 'DockComponent', comp(V, 'TimerBox'))),
    event('Button', 'StartButton', 'Click',
          set_('Clock', 'Clock1', 'TimerEnabled', not_(get('Clock', 'Clock1', 'TimerEnabled')))),
    event('Clock', 'Clock1', 'Timer',
          gset('seconds', add(gget('seconds'), num(1))),
          set_('Label', 'TimeLabel', 'Text', gget('seconds'))),
    event(*FW, 'BubbleClick', call(*FW, 'BringAppToFront'))])

# 43. Paint with layers, the paint bucket and undo
CV = ('Canvas', 'Canvas1')
ex('LayerPaint', 'drawing', 'format_paint',
   [C('Canvas', 'Canvas1', Width=FILL, Height=FILL, LineWidth='6', PaintColor='&HFF4F46E5', FillGap='2'),
    C(H, 'Tools', btn('PenButton', 'pen', Width=FILL), btn('BucketButton', 'bucket', Width=FILL),
      btn('UndoButton', 'undo', Width=FILL), Width=FILL),
    C(H, 'Colors', C('Button', 'BlueButton', BackgroundColor='&HFF4F46E5', Width=FILL),
      C('Button', 'OrangeButton', BackgroundColor='&HFFF97316', Width=FILL),
      C('Button', 'GreenButton', BackgroundColor='&HFF22C55E', Width=FILL), Width=FILL),
    btn('LayerButton', 'hideSketch', Width=FILL)],
   [gdecl('bucket', false()),
    event('Form', 'Screen1', 'Initialize',
          call(*CV, 'AddLayer', text('colors')), call(*CV, 'AddLayer', text('sketch')),
          set_('Canvas', 'Canvas1', 'ActiveLayer', text('sketch'))),
    event('Canvas', 'Canvas1', 'Dragged',
          if_(not_(gget('bucket')),
              call(*CV, 'DrawLine', lget('prevX'), lget('prevY'), lget('currentX'), lget('currentY')))),
    event('Canvas', 'Canvas1', 'Touched',
          if_(gget('bucket'),
              call(*CV, 'FloodFill', lget('x'), lget('y'), get('Canvas', 'Canvas1', 'PaintColor'), num(40)))),
    event('Button', 'PenButton', 'Click', gset('bucket', false()),
          set_('Canvas', 'Canvas1', 'ActiveLayer', text('sketch'))),
    event('Button', 'BucketButton', 'Click', gset('bucket', true()),
          set_('Canvas', 'Canvas1', 'ActiveLayer', text('colors'))),
    event('Button', 'UndoButton', 'Click', call(*CV, 'Undo')),
    event('Button', 'BlueButton', 'Click', set_('Canvas', 'Canvas1', 'PaintColor', num(-11581723))),
    event('Button', 'OrangeButton', 'Click', set_('Canvas', 'Canvas1', 'PaintColor', num(-438506))),
    event('Button', 'GreenButton', 'Click', set_('Canvas', 'Canvas1', 'PaintColor', num(-14498466))),
    event('Button', 'LayerButton', 'Click', call(*CV, 'SetLayerOpacity', text('sketch'), num(0.2)))])

# 44. Dead pixel fixer: flash red, green, blue, white and black over the whole screen
ex('DeadPixelFixer', 'sensors', 'screenshot_monitor',
   [C(V, 'Controls',
      label('HelpLabel', '{{pixelHelp}}', Width=FILL, HasMargins='True'),
      btn('StartButton', 'start', Width=FILL), Width=FILL),
    C('Canvas', 'FlashCanvas', Width=FILL, Height=FILL, Visible='False', BackgroundColor='&HFF000000'),
    C('Clock', 'Clock1', TimerEnabled='False', TimerInterval='100'), C('DeviceInfo', 'DeviceInfo1')],
   [gdecl('colors', make_list(num(-65536), num(-16711936), num(-16776961), num(-1), num(-16777216))),
    gdecl('index', num(0)),
    event('Button', 'StartButton', 'Click',
          set_(V, 'Controls', 'Visible', false()), set_('Canvas', 'FlashCanvas', 'Visible', true()),
          set_('DeviceInfo', 'DeviceInfo1', 'KeepScreenOn', true()),
          set_('DeviceInfo', 'DeviceInfo1', 'HideSystemBars', true()),
          set_('Clock', 'Clock1', 'TimerEnabled', true())),
    event('Clock', 'Clock1', 'Timer',
          gset('index', add(gget('index'), num(1))),
          if_(cmp('GT', gget('index'), num(5)), gset('index', num(1))),
          set_('Canvas', 'FlashCanvas', 'BackgroundColor', list_select(gget('colors'), gget('index')))),
    event('Canvas', 'FlashCanvas', 'Touched',
          set_('Clock', 'Clock1', 'TimerEnabled', false()),
          set_('Canvas', 'FlashCanvas', 'Visible', false()), set_(V, 'Controls', 'Visible', true()),
          set_('DeviceInfo', 'DeviceInfo1', 'KeepScreenOn', false()),
          set_('DeviceInfo', 'DeviceInfo1', 'HideSystemBars', false()))])
# 45-47. FirebaseDB: data shared live between every phone that runs the app.
# Each one needs the user's own Realtime Database: FirebaseURL and ApiKey in FirebaseDB1.
FB_URL = 'https://your-project-default-rtdb.firebaseio.com/'


def firebase(bucket):
    return C('FirebaseDB', 'FirebaseDB1', FirebaseURL=FB_URL, ProjectBucket=bucket)


def fb_setup_help():
    return [label('SetupLabel', '{{fbSetup}}', Width=FILL, FontSize='12', HasMargins='True'),
            C('Notifier', 'Notifier1')]


def fb_error():
    return event('FirebaseDB', 'FirebaseDB1', 'FirebaseError',
                 call('Notifier', 'Notifier1', 'ShowAlert', join(T('fbSetup'), text(' '), lget('message'))))


def fb_value(tag, *then):
    """Runs then for GotValue and DataChanged when the tag matches."""
    return [event('FirebaseDB', 'FirebaseDB1', ev, if_(eq(lget('tag'), text(tag)), list(then)))
            for ev in ('GotValue', 'DataChanged')]


# 45. Chat room
ex('FirebaseChat', 'cloud', 'forum',
   fb_setup_help() + [
    C('TextBox', 'NameBox', Hint='{{yourName}}', Width=FILL, FontSize='16'),
    C('ListView', 'Messages', Width=FILL, Height=FILL),
    C(H, 'SendRow', C('TextBox', 'MessageBox', Hint='{{typeMessage}}', Width=FILL, FontSize='16'),
      btn('SendButton', 'send'), Width=FILL, AlignVertical='2'),
    firebase('FirebaseChat')],
   [event('Form', 'Screen1', 'Initialize',
          call('FirebaseDB', 'FirebaseDB1', 'GetValue', text('messages'), empty_list())),
    *fb_value('messages', set_('ListView', 'Messages', 'Elements', lget('value'))),
    event('Button', 'SendButton', 'Click',
          if_(not_(is_empty(get('TextBox', 'MessageBox', 'Text'))),
              [call('FirebaseDB', 'FirebaseDB1', 'AppendValue', text('messages'),
                    join(get('TextBox', 'NameBox', 'Text'), text(': '), get('TextBox', 'MessageBox', 'Text'))),
               set_('TextBox', 'MessageBox', 'Text', text(''))])),
    fb_error()])

# 46. Live poll: every vote shows on every phone at once
def poll_option(key, tag):
    return C(H, 'Row' + tag, btn('Vote' + tag, key, Width=FILL),
             label('Count' + tag, '0', FontSize='22', FontBold='True', Width='60', TextAlignment='1'),
             Width=FILL, AlignVertical='2')


ex('FirebasePoll', 'cloud', 'how_to_vote',
   fb_setup_help() + [
    label('QuestionLabel', '{{pollQuestion}}', FontSize='22', FontBold='True', Width=FILL, TextAlignment='1',
          HasMargins='True'),
    poll_option('petCat', 'A'), poll_option('petDog', 'B'), poll_option('petBird', 'C'),
    firebase('FirebasePoll')],
   [event('Form', 'Screen1', 'Initialize',
          *[call('FirebaseDB', 'FirebaseDB1', 'GetValue', text(t), num(0)) for t in 'ABC'])] +
   [b for t in 'ABC' for b in fb_value(t, set_('Label', 'Count' + t, 'Text', lget('value')))] +
   [event('Button', 'Vote' + t, 'Click',
          call('FirebaseDB', 'FirebaseDB1', 'StoreValue', text(t),
               add(get('Label', 'Count' + t, 'Text'), num(1)))) for t in 'ABC'] +
   [fb_error()])

# 47. Shared shopping list: add on one phone, see it on all of them
ex('SharedList', 'cloud', 'shopping_cart',
   fb_setup_help() + [
    C(H, 'AddRow', C('TextBox', 'ItemBox', Hint='{{newItem}}', Width=FILL, FontSize='16'),
      btn('AddButton', 'add'), Width=FILL, AlignVertical='2'),
    label('HintLabel', '{{tapToRemoveShared}}', FontSize='12'),
    C('ListView', 'ItemList', Width=FILL, Height=FILL),
    firebase('SharedList')],
   [gdecl('items', empty_list()),
    event('Form', 'Screen1', 'Initialize',
          call('FirebaseDB', 'FirebaseDB1', 'GetValue', text('items'), empty_list())),
    *fb_value('items', gset('items', lget('value')), set_('ListView', 'ItemList', 'Elements', gget('items'))),
    event('Button', 'AddButton', 'Click',
          if_(not_(is_empty(get('TextBox', 'ItemBox', 'Text'))),
              [call('FirebaseDB', 'FirebaseDB1', 'AppendValue', text('items'), get('TextBox', 'ItemBox', 'Text')),
               set_('TextBox', 'ItemBox', 'Text', text(''))])),
    event('ListView', 'ItemList', 'AfterPicking',
          list_remove(gget('items'), get('ListView', 'ItemList', 'SelectionIndex')),
          call('FirebaseDB', 'FirebaseDB1', 'StoreValue', text('items'), gget('items'))),
    fb_error()])
# 45. A book with page turns from a PDF in Media, or from any link
ex('PdfBook', 'media', 'auto_stories',
   [C(H, 'LinkRow', C('TextBox', 'LinkBox', Hint='{{pdfLink}}', Width=FILL),
      btn('OpenButton', 'open'), Width=FILL, AlignVertical='2'),
    C('DropdownMenu', 'StyleMenu', ItemsFromString='Book,Slide,Scroll', Text='{{pageStyle}}', Width=FILL),
    C('PdfViewer', 'PdfViewer1', Source='book.pdf', PageStyle='Book', Width=FILL, Height=FILL),
    C(H, 'Pager', btn('PrevButton', 'previous'),
      label('PageLabel', '', Width=FILL, TextAlignment='1'),
      btn('NextButton', 'next'), Width=FILL, AlignVertical='2'),
    C('Notifier', 'Notifier1')],
   [gdecl('pages', num(0)),
    event('Button', 'OpenButton', 'Click',
          if_(not_(is_empty(get('TextBox', 'LinkBox', 'Text'))),
              set_('PdfViewer', 'PdfViewer1', 'Url', get('TextBox', 'LinkBox', 'Text')))),
    event('DropdownMenu', 'StyleMenu', 'ItemSelected', set_('PdfViewer', 'PdfViewer1', 'PageStyle', lget('item'))),
    event('PdfViewer', 'PdfViewer1', 'DocumentLoaded', gset('pages', lget('pageCount'))),
    event('PdfViewer', 'PdfViewer1', 'PageChanged',
          set_('Label', 'PageLabel', 'Text', join(lget('page'), text(' / '), gget('pages')))),
    event('PdfViewer', 'PdfViewer1', 'ErrorOccurred', call('Notifier', 'Notifier1', 'ShowAlert', lget('message'))),
    event('Button', 'PrevButton', 'Click', call('PdfViewer', 'PdfViewer1', 'PreviousPage')),
    event('Button', 'NextButton', 'Click', call('PdfViewer', 'PdfViewer1', 'NextPage'))])
EX[-1]['assets'] = ['book.pdf']

# 46. Math formulas with LaTeX
LX = ('LatexViewer', 'LatexViewer1')
FORMULAS = (('QuadraticButton', 'quadratic', r'x = \frac{-b \pm \sqrt{b^2 - 4ac}}{2a}'),
            ('PythagorasButton', 'pythagoras', r'a^2 + b^2 = c^2'),
            ('EnergyButton', 'energy', r'E = mc^2 \qquad F = m \cdot a'),
            ('AreaButton', 'circleArea', r'A = \pi r^2 = \int_0^{r} 2\pi t \, dt'))
ex('MathFormulas', 'basics', 'function',
   [C('LatexViewer', 'LatexViewer1', Latex=FORMULAS[0][2], FontSize='24', Width=FILL, Height='160'),
    C(H, 'Row1', btn('QuadraticButton', 'quadratic', Width=FILL), btn('PythagorasButton', 'pythagoras', Width=FILL),
      Width=FILL),
    C(H, 'Row2', btn('EnergyButton', 'energy', Width=FILL), btn('AreaButton', 'circleArea', Width=FILL), Width=FILL),
    C('TextBox', 'FormulaBox', Hint='{{typeLatex}}', MultiLine='True', Width=FILL),
    btn('ShowButton', 'showFormula', Width=FILL),
    label('ErrorLabel', '', FontSize='12', TextColor='&HFFD32F2F', Width=FILL)],
   [event('Button', b, 'Click', set_(*LX, 'Latex', text(f))) for b, _, f in FORMULAS] +
   [event('Button', 'ShowButton', 'Click', set_(*LX, 'Latex', get('TextBox', 'FormulaBox', 'Text'))),
    event('LatexViewer', 'LatexViewer1', 'Rendered', set_('Label', 'ErrorLabel', 'Text', lget('errors'))),
    event('LatexViewer', 'LatexViewer1', 'OnError', set_('Label', 'ErrorLabel', 'Text', lget('message')))])

# 47. Habit cards: three CardViews that turn green when the goal is reached
HABITS = (('Water', 'water', 8), ('Reading', 'reading', 3), ('Exercise', 'exercise', 4))
def habit_card(name, key, goal):
    return C('CardView', name + 'Card',
             label(name + 'Title', '{{%s}}' % key, FontBold='True', FontSize='18', Width=FILL),
             C(H, name + 'Row', label(name + 'Count', '0 / %d' % goal, FontSize='28', Width=FILL),
               btn(name + 'Button', 'plusOne'), Width=FILL, AlignVertical='2'),
             Width=FILL, CornerRadius='18', Elevation='4', Padding='14', BackgroundColor='&HFFFFFFFF')
ex('HabitCards', 'basics', 'checklist',
   [label('Intro', '{{habitIntro}}', Width=FILL, HasMargins='True')] +
   [habit_card(n, k, g) for n, k, g in HABITS] +
   [btn('ResetButton', 'reset', Width=FILL)],
   [gdecl('counts', make_list(num(0), num(0), num(0)))] +
   [event('Button', n + 'Button', 'Click',
          list_replace(gget('counts'), num(i + 1), add(list_select(gget('counts'), num(i + 1)), num(1))),
          set_('Label', n + 'Count', 'Text', join(list_select(gget('counts'), num(i + 1)), text(' / %d' % g))),
          if_(cmp('GTE', list_select(gget('counts'), num(i + 1)), num(g)),
              set_('CardView', n + 'Card', 'BackgroundColor', color_num(0xFFC8E6C9))))
    for i, (n, k, g) in enumerate(HABITS)] +
   [event('Button', 'ResetButton', 'Click',
          gset('counts', make_list(num(0), num(0), num(0))),
          *[s for n, k, g in HABITS for s in (set_('Label', n + 'Count', 'Text', text('0 / %d' % g)),
                                              set_('CardView', n + 'Card', 'BackgroundColor', color_num(0xFFFFFFFF)))])])

# 48. Build a form while the app runs with DynamicComponents
ex('FormBuilder', 'basics', 'dynamic_form',
   [C(H, 'AddRow', C('TextBox', 'QuestionBox', Hint='{{newQuestion}}', Width=FILL),
      btn('AddButton', 'add'), Width=FILL, AlignVertical='2'),
    C('VerticalScrollArrangement', 'FormBox', Width=FILL, Height=FILL),
    btn('ReadButton', 'readAnswers', Width=FILL),
    label('AnswersLabel', '', Width=FILL, HasMargins='True'),
    C('DynamicComponents', 'DynamicComponents1', IncludeComponents='Label,TextBox')],
   [gdecl('count', num(0)), gdecl('questions', empty_list()), gdecl('made', text('')),
    event('Button', 'AddButton', 'Click',
          if_(not_(is_empty(get('TextBox', 'QuestionBox', 'Text'))), _stmts([
              gset('count', add(gget('count'), num(1))),
              list_add(gget('questions'), get('TextBox', 'QuestionBox', 'Text')),
              gset('made', call(*DYN, 'Create', comp('VerticalScrollArrangement', 'FormBox'), text('Label'),
                   join(text('question'), gget('count')),
                   dict_(('Text', get('TextBox', 'QuestionBox', 'Text')), ('FontBold', true()), ('FontSize', num(16))))),
              gset('made', call(*DYN, 'Create', comp('VerticalScrollArrangement', 'FormBox'), text('TextBox'),
                   join(text('answer'), gget('count')), dict_(('Width', text('fill')), ('Hint', T('yourAnswer'))))),
              set_('TextBox', 'QuestionBox', 'Text', text(''))]))),
    event('Button', 'ReadButton', 'Click',
          local([('lines', text(''))],
                for_range('i', num(1), gget('count'),
                          lset('lines', join(lget('lines'), list_select(gget('questions'), lget('i')), text(': '),
                                             call(*DYN, 'GetProperty',
                                                  call(*DYN, 'GetComponent', join(text('answer'), lget('i'))),
                                                  text('Text')),
                                             text('\n')))),
                set_('Label', 'AnswersLabel', 'Text', lget('lines'))))])

# 49. YouTube player: paste a link or an id
ex('YouTubeLink', 'media', 'ondemand_video',
   [C(H, 'LinkRow', C('TextBox', 'LinkBox', Hint='{{pasteYoutube}}', Width=FILL),
      btn('LoadButton', 'open'), Width=FILL, AlignVertical='2'),
    C('YouTubePlayer', 'YouTubePlayer1', VideoId='aqz-KE-bpKQ', Width=FILL, Height='220'),
    C(H, 'Controls', btn('PlayButton', 'play', Width=FILL), btn('PauseButton', 'pause', Width=FILL),
      btn('StopButton', 'stop', Width=FILL), Width=FILL),
    label('VolumeLabel', '{{volume}}', Width=FILL),
    C('Slider', 'VolumeSlider', MinValue='0', MaxValue='100', ThumbPosition='80', Width=FILL),
    label('StateLabel', '', Width=FILL, TextAlignment='1', HasMargins='True')],
   [event('Button', 'LoadButton', 'Click',
          if_(not_(is_empty(get('TextBox', 'LinkBox', 'Text'))),
              call(*YT, 'LoadVideo', get('TextBox', 'LinkBox', 'Text')))),
    event('Button', 'PlayButton', 'Click', call(*YT, 'Play')),
    event('Button', 'PauseButton', 'Click', call(*YT, 'Pause')),
    event('Button', 'StopButton', 'Click', call(*YT, 'Stop')),
    event('Slider', 'VolumeSlider', 'PositionChanged', call(*YT, 'SetVolume', round_(lget('thumbPosition')))),
    event('YouTubePlayer', 'YouTubePlayer1', 'StateChanged', set_('Label', 'StateLabel', 'Text', lget('state'))),
    event('YouTubePlayer', 'YouTubePlayer1', 'VideoEnded', set_('Label', 'StateLabel', 'Text', T('videoEnded'))),
    event('YouTubePlayer', 'YouTubePlayer1', 'ErrorOccurred', set_('Label', 'StateLabel', 'Text', lget('message')))])

# 50. Translate text with the free MyMemory service
ex('TextTranslator', 'web', 'g_translate',
   [C('TextBox', 'SourceBox', Hint='{{textToTranslate}}', MultiLine='True', Height='120', Width=FILL),
    C('DropdownMenu', 'LanguageMenu', ItemsFromString='en,pt,es,fr,de,it,ja,zh', Text='{{toLanguage}}', Width=FILL),
    btn('TranslateButton', 'translate', Width=FILL),
    label('ResultLabel', '', FontSize='20', Width=FILL, HasMargins='True'),
    btn('SpeakButton', 'speak', Width=FILL),
    C('Translator', 'Translator1', Provider='MyMemory'), C('TextToSpeech', 'TextToSpeech1')],
   [event('Button', 'TranslateButton', 'Click',
          set_('Label', 'ResultLabel', 'Text', T('translating')),
          call('Translator', 'Translator1', 'RequestTranslation', get('DropdownMenu', 'LanguageMenu', 'Selection'),
               get('TextBox', 'SourceBox', 'Text'))),
    event('Translator', 'Translator1', 'GotTranslation', set_('Label', 'ResultLabel', 'Text', lget('translation'))),
    event('Button', 'SpeakButton', 'Click',
          set_('TextToSpeech', 'TextToSpeech1', 'Language', get('DropdownMenu', 'LanguageMenu', 'Selection')),
          call('TextToSpeech', 'TextToSpeech1', 'Speak', get('Label', 'ResultLabel', 'Text')))])

# 51. Distance between two points on the map
ex('MapDistance', 'web', 'straighten',
   [label('InfoLabel', '{{tapTwoPoints}}', Width=FILL, HasMargins='True', FontBold='True'),
    C('Map', 'Map1',
      C('Marker', 'MarkerA', Latitude='-5.0892', Longitude='-42.8019', Title='A'),
      C('Marker', 'MarkerB', Latitude='-5.0700', Longitude='-42.7900', Title='B'),
      C('LineString', 'Route', PointsFromString='[[-5.0892,-42.8019],[-5.0700,-42.7900]]', StrokeWidth='4'),
      Width=FILL, Height=FILL, CenterFromString='-5.08, -42.795', ZoomLevel='13', ShowZoom='True', ShowScale='True')],
   [gdecl('moveA', true()),
    event('Map', 'Map1', 'TapAtPoint',
          if_(gget('moveA'),
              call('Marker', 'MarkerA', 'SetLocation', lget('latitude'), lget('longitude')),
              call('Marker', 'MarkerB', 'SetLocation', lget('latitude'), lget('longitude'))),
          gset('moveA', not_(gget('moveA'))),
          set_('LineString', 'Route', 'PointsFromString',
               join(text('[['), get('Marker', 'MarkerA', 'Latitude'), text(','), get('Marker', 'MarkerA', 'Longitude'),
                    text('],['), get('Marker', 'MarkerB', 'Latitude'), text(','),
                    get('Marker', 'MarkerB', 'Longitude'), text(']]'))),
          set_('Label', 'InfoLabel', 'Text',
               join(T('distance'), text(': '),
                    fmt(div(call('Marker', 'MarkerA', 'DistanceToPoint', get('Marker', 'MarkerB', 'Latitude'),
                                 get('Marker', 'MarkerB', 'Longitude')), num(1000)), 2),
                    text(' km'))))])

# 52. Class grades with DataScience: average, trend and grades out of line
GRADES = (7.5, 8.0, 6.5, 8.5, 2.0, 9.0)
ex('GradeStats', 'charts', 'school',
   [C(DASH, 'GradesChart', ChartType='Bar', Title='{{myGrades}}', Maximum='10', Minimum='0', Decimals='1',
      Palette='Vivid', Width=FILL),
    C(H, 'Cards', C(DASH, 'AverageCard', ChartType='KPI', Title='{{average}}', Height='130', Width=FILL),
      C(DASH, 'NextCard', ChartType='KPI', Title='{{nextGrade}}', Height='130', Width=FILL), Width=FILL),
    C(H, 'AddRow', C('TextBox', 'GradeBox', Hint='{{newGrade}}', NumbersOnly='True', Width=FILL),
      btn('AddButton', 'add'), Width=FILL, AlignVertical='2'),
    label('ChoiceLabel', '', Width=FILL, HasMargins='True'),
    C('Regression', 'Regression1'), C('AnomalyDetection', 'AnomalyDetection1')],
   [gdecl('grades', make_list(*[num(g) for g in GRADES])),
    proc('refresh', [],
         local([('names', empty_list()), ('xs', empty_list()), ('sum', num(0))],
               for_range('i', num(1), list_length(gget('grades')),
                         list_add(lget('names'), join(T('test'), text(' '), lget('i'))),
                         list_add(lget('xs'), lget('i')),
                         lset('sum', add(lget('sum'), list_select(gget('grades'), lget('i'))))),
               call(DASH, 'GradesChart', 'SetData', lget('names'), gget('grades')),
               call(DASH, 'AverageCard', 'SetKPI', fmt(div(lget('sum'), list_length(gget('grades'))), 1),
                    T('average'), num(0)),
               call(DASH, 'NextCard', 'SetKPI',
                    fmt(add(mul(call(*REG, 'CalculateLineOfBestFitValue', lget('xs'), gget('grades'),
                                     opt('LOBFValues', 'Slope')), add(list_length(gget('grades')), num(1))),
                            call(*REG, 'CalculateLineOfBestFitValue', lget('xs'), gget('grades'),
                                 opt('LOBFValues', 'Yintercept'))), 1),
                    T('trend'), num(0)),
               SHOW('outOfLine', call('AnomalyDetection', 'AnomalyDetection1', 'DetectAnomalies',
                                      gget('grades'), num(1.5))))),
    event('Form', 'Screen1', 'Initialize', pcall('refresh')),
    event('Button', 'AddButton', 'Click',
          if_(not_(is_empty(get('TextBox', 'GradeBox', 'Text'))), _stmts([
              list_add(gget('grades'), get('TextBox', 'GradeBox', 'Text')),
              set_('TextBox', 'GradeBox', 'Text', text('')),
              pcall('refresh')])))])

# 53. Physics lab: acceleration, light and air pressure from the phone sensors
ex('PhysicsSensors', 'sensors', 'science',
   [C(DASH, 'AccelChart', ChartType='Line', Title='{{acceleration}}', Suffix=' m/s²', Decimals='1',
      Palette='Ocean', ShowLegend='True', Animated='False', Width=FILL),
    label('ForceLabel', '', FontSize='18', FontBold='True', Width=FILL, HasMargins='True'),
    label('LightLabel', '', Width=FILL, HasMargins='True'),
    label('PressureLabel', '', Width=FILL, HasMargins='True'),
    label('ShakeLabel', '{{shakePhone}}', Width=FILL, HasMargins='True'),
    C('AccelerometerSensor', 'AccelerometerSensor1', MinimumInterval='200'),
    C('LightSensor', 'LightSensor1'), C('Barometer', 'Barometer1')],
   [gdecl('tick', num(0)), gdecl('shakes', num(0)),
    event('Form', 'Screen1', 'Initialize',
          set_(DASH, 'AccelChart', 'SeriesNames', make_list(text('x'), text('y'), text('z')))),
    event('AccelerometerSensor', 'AccelerometerSensor1', 'AccelerationChanged',
          gset('tick', add(gget('tick'), num(1))),
          call(DASH, 'AccelChart', 'AddPoint', gget('tick'),
               make_list(fmt(lget('xAccel'), 1), fmt(lget('yAccel'), 1), fmt(lget('zAccel'), 1))),
          call(DASH, 'AccelChart', 'KeepLast', num(30)),
          set_('Label', 'ForceLabel', 'Text',
               join(text('|a| = '),
                    fmt(single('ROOT', add(mul(lget('xAccel'), lget('xAccel')), mul(lget('yAccel'), lget('yAccel')),
                                           mul(lget('zAccel'), lget('zAccel')))), 2),
                    text(' m/s²  ('),
                    fmt(div(single('ROOT', add(mul(lget('xAccel'), lget('xAccel')),
                                               mul(lget('yAccel'), lget('yAccel')),
                                               mul(lget('zAccel'), lget('zAccel')))), num(9.81)), 2),
                    text(' g)')))),
    event('AccelerometerSensor', 'AccelerometerSensor1', 'Shaking',
          gset('shakes', add(gget('shakes'), num(1))),
          set_('Label', 'ShakeLabel', 'Text', join(T('shakes'), text(': '), gget('shakes')))),
    event('LightSensor', 'LightSensor1', 'LightChanged',
          set_('Label', 'LightLabel', 'Text', join(T('light'), text(': '), fmt(lget('lux'), 0), text(' lux')))),
    event('Barometer', 'Barometer1', 'AirPressureChanged',
          set_('Label', 'PressureLabel', 'Text',
               join(T('airPressure'), text(': '), fmt(lget('pressure'), 1), text(' hPa'))))])

# 54. Open other apps with ActivityStarter
AS = ('ActivityStarter', 'ActivityStarter1')
def start(action, uri):
    return [set_(*AS, 'Action', text(action)), set_(*AS, 'DataUri', text(uri)),
            set_(*AS, 'DataType', text('')), set_(*AS, 'ExtraKey', text('')), set_(*AS, 'ExtraValue', text('')),
            call(*AS, 'StartActivity')]
ex('QuickActions', 'basics', 'rocket_launch',
   [label('Intro', '{{quickIntro}}', Width=FILL, HasMargins='True'),
    btn('MapButton', 'openMap', Width=FILL),
    btn('DialButton', 'callNumber', Width=FILL),
    btn('WebButton', 'openSite', Width=FILL),
    btn('ShareButton', 'shareText', Width=FILL),
    btn('SettingsButton', 'openSettings', Width=FILL),
    C('ActivityStarter', 'ActivityStarter1'), C('Notifier', 'Notifier1')],
   [event('Button', 'MapButton', 'Click', *start('android.intent.action.VIEW', 'geo:0,0?q=Teresina')),
    event('Button', 'DialButton', 'Click', *start('android.intent.action.DIAL', 'tel:190')),
    event('Button', 'WebButton', 'Click', *start('android.intent.action.VIEW', 'https://appinventor.mit.edu')),
    event('Button', 'ShareButton', 'Click',
          set_(*AS, 'Action', text('android.intent.action.SEND')), set_(*AS, 'DataUri', text('')),
          set_(*AS, 'DataType', text('text/plain')), set_(*AS, 'ExtraKey', text('android.intent.extra.TEXT')),
          set_(*AS, 'ExtraValue', T('shareMessage')), call(*AS, 'StartActivity')),
    event('Button', 'SettingsButton', 'Click', *start('android.settings.SETTINGS', '')),
    event('ActivityStarter', 'ActivityStarter1', 'ActivityError',
          call('Notifier', 'Notifier1', 'ShowAlert', lget('message')))])

# 55. Drive a LEGO MINDSTORMS EV3 robot
EV3 = ('Ev3Motors', 'Ev3Motors1')
POWER = lambda: round_(get('Slider', 'PowerSlider', 'ThumbPosition'))
ex('LegoRover', 'robots', 'precision_manufacturing',
   [C(H, 'Top', C('ListPicker', 'ConnectPicker', Text='{{connect}}', Width=FILL, Shape='1'),
      btn('DisconnectButton', 'disconnect', Width=FILL), Width=FILL),
    label('StatusLabel', '{{notConnected}}', Width=FILL, TextAlignment='1', FontBold='True'),
    C(V, 'Pad',
      C('Button', 'ForwardButton', Text='▲', **DIR),
      C(H, 'Middle', C('Button', 'LeftButton', Text='◀', **DIR), C('Button', 'StopButton', Text='■', **DIR),
        C('Button', 'RightButton', Text='▶', **DIR)),
      C('Button', 'BackButton', Text='▼', **DIR),
      AlignHorizontal='3', Width=FILL),
    label('PowerLabel', '{{power}}', Width=FILL, TextAlignment='1'),
    C('Slider', 'PowerSlider', MinValue='10', MaxValue='100', ThumbPosition='60', Width=FILL),
    label('HelpLabel', '{{ev3Help}}', FontSize='12', Width=FILL),
    C('BluetoothClient', 'BluetoothClient1'),
    C('Ev3Motors', 'Ev3Motors1', BluetoothClient='BluetoothClient1', MotorPorts='BC')],
   [event('ListPicker', 'ConnectPicker', 'BeforePicking',
          set_('ListPicker', 'ConnectPicker', 'Elements', get('BluetoothClient', 'BluetoothClient1', 'AddressesAndNames'))),
    event('ListPicker', 'ConnectPicker', 'AfterPicking',
          if_(call('BluetoothClient', 'BluetoothClient1', 'Connect', get('ListPicker', 'ConnectPicker', 'Selection')),
              set_('Label', 'StatusLabel', 'Text', T('connected')),
              set_('Label', 'StatusLabel', 'Text', T('notConnected')))),
    event('Button', 'DisconnectButton', 'Click',
          call(*EV3, 'Stop', true()),
          call('BluetoothClient', 'BluetoothClient1', 'Disconnect'),
          set_('Label', 'StatusLabel', 'Text', T('notConnected'))),
    event('Button', 'ForwardButton', 'Click', call(*EV3, 'RotateSyncIndefinitely', POWER(), num(0))),
    event('Button', 'BackButton', 'Click', call(*EV3, 'RotateSyncIndefinitely', neg(POWER()), num(0))),
    event('Button', 'LeftButton', 'Click', call(*EV3, 'RotateSyncIndefinitely', POWER(), num(-100))),
    event('Button', 'RightButton', 'Click', call(*EV3, 'RotateSyncIndefinitely', POWER(), num(100))),
    event('Button', 'StopButton', 'Click', call(*EV3, 'Stop', true()))])

# 56. Arduino over Bluetooth with Firmata: LED, servo and a sensor
ARD = ('Arduino', 'Arduino1')
ex('ArduinoLab', 'robots', 'developer_board',
   [C(H, 'Top', C('ListPicker', 'ConnectPicker', Text='{{connect}}', Width=FILL, Shape='1'),
      btn('DisconnectButton', 'disconnect', Width=FILL), Width=FILL),
    label('StatusLabel', '{{notConnected}}', Width=FILL, TextAlignment='1', FontBold='True'),
    C('Switch', 'LedSwitch', Text='{{ledPin13}}', Width=FILL, FontSize='18'),
    label('ServoLabel', '{{servoPin9}}', Width=FILL),
    C('Slider', 'ServoSlider', MinValue='0', MaxValue='180', ThumbPosition='90', Width=FILL),
    label('SensorLabel', '{{sensorA0}}', FontSize='20', Width=FILL, HasMargins='True'),
    label('HelpLabel', '{{arduinoHelp}}', FontSize='12', Width=FILL),
    C('BluetoothClient', 'BluetoothClient1'),
    C('Arduino', 'Arduino1', BluetoothClient='BluetoothClient1'), C('Notifier', 'Notifier1')],
   [event('ListPicker', 'ConnectPicker', 'BeforePicking',
          set_('ListPicker', 'ConnectPicker', 'Elements', get('BluetoothClient', 'BluetoothClient1', 'AddressesAndNames'))),
    event('ListPicker', 'ConnectPicker', 'AfterPicking',
          if_(not_(call('BluetoothClient', 'BluetoothClient1', 'Connect', get('ListPicker', 'ConnectPicker', 'Selection'))),
              set_('Label', 'StatusLabel', 'Text', T('notConnected')))),
    event('Arduino', 'Arduino1', 'Connected',
          set_('Label', 'StatusLabel', 'Text', join(T('connected'), text(' (Firmata '), lget('firmataVersion'), text(')'))),
          call(*ARD, 'PinMode', num(13), text('OUTPUT')),
          call(*ARD, 'PinMode', num(9), text('SERVO')),
          call(*ARD, 'ReadAnalog', num(0), true())),
    event('Button', 'DisconnectButton', 'Click',
          call(*ARD, 'Reset'),
          call('BluetoothClient', 'BluetoothClient1', 'Disconnect'),
          set_('Label', 'StatusLabel', 'Text', T('notConnected'))),
    event('Switch', 'LedSwitch', 'Changed', call(*ARD, 'DigitalWrite', num(13), get('Switch', 'LedSwitch', 'On'))),
    event('Slider', 'ServoSlider', 'PositionChanged', call(*ARD, 'ServoWrite', num(9), round_(lget('thumbPosition')))),
    event('Arduino', 'Arduino1', 'AnalogChanged',
          set_('Label', 'SensorLabel', 'Text', join(T('sensorA0'), text(': '), lget('value')))),
    event('Arduino', 'Arduino1', 'ErrorOccurred', call('Notifier', 'Notifier1', 'ShowAlert', lget('message')))])

# 57. Notes with EnhancedDB: tables, keys and a JSON backup
EDB = ('EnhancedDB', 'EnhancedDB1')
ex('NotesDB', 'data', 'database',
   [C('TextBox', 'TitleBox', Hint='{{noteTitle}}', Width=FILL),
    C('TextBox', 'NoteBox', Hint='{{noteText}}', MultiLine='True', Height='100', Width=FILL),
    C(H, 'Actions', btn('SaveButton', 'save', Width=FILL), btn('DeleteButton', 'delete', Width=FILL),
      btn('BackupButton', 'backup', Width=FILL), Width=FILL),
    label('CountLabel', '', Width=FILL, HasMargins='True'),
    C('ListView', 'NotesList', Width=FILL, Height=FILL),
    C('EnhancedDB', 'EnhancedDB1', DatabaseName='Notes', Table='notes'), C('Notifier', 'Notifier1')],
   [proc('showNotes', [],
         set_('ListView', 'NotesList', 'Elements', call(*EDB, 'GetAllKeys')),
         set_('Label', 'CountLabel', 'Text', join(T('notes'), text(': '), call(*EDB, 'Count')))),
    event('Form', 'Screen1', 'Initialize', pcall('showNotes')),
    event('Button', 'SaveButton', 'Click',
          if_(not_(is_empty(get('TextBox', 'TitleBox', 'Text'))), _stmts([
              call(*EDB, 'SetValue', get('TextBox', 'TitleBox', 'Text'), get('TextBox', 'NoteBox', 'Text')),
              pcall('showNotes')]))),
    event('ListView', 'NotesList', 'AfterPicking',
          set_('TextBox', 'TitleBox', 'Text', get('ListView', 'NotesList', 'Selection')),
          set_('TextBox', 'NoteBox', 'Text', call(*EDB, 'GetValue', get('ListView', 'NotesList', 'Selection'), text('')))),
    event('Button', 'DeleteButton', 'Click',
          call(*EDB, 'Remove', get('TextBox', 'TitleBox', 'Text')),
          set_('TextBox', 'TitleBox', 'Text', text('')), set_('TextBox', 'NoteBox', 'Text', text('')),
          pcall('showNotes')),
    event('Button', 'BackupButton', 'Click',
          call('Notifier', 'Notifier1', 'ShowMessageDialog', call(*EDB, 'ExportDB'), T('backup'), T('ok'))),
    event('EnhancedDB', 'EnhancedDB1', 'ErrorOccurred', call('Notifier', 'Notifier1', 'ShowAlert', lget('message')))])


# 58. Google Play Games: sign-in, an achievement and a leaderboard in a tap game
PG = ('PlayGames', 'PlayGames1')
ex('PlayGamesTap', 'games', 'sports_esports',
   [label('PlayerLabel', '{{notSignedIn}}', FontBold='True', Width=FILL, TextAlignment='1', HasMargins='True'),
    btn('SignInButton', 'signInPlayGames', Width=FILL),
    label('ScoreLabel', '0', FontSize='64', FontBold='True', Width=FILL, TextAlignment='1'),
    btn('TapButton', 'tapFast', Width=FILL, Height='120', FontSize='24'),
    label('TimeLabel', '10', FontSize='20', Width=FILL, TextAlignment='1'),
    C(H, 'Boards', btn('AchievementsButton', 'achievements', Width=FILL),
      btn('LeaderboardButton', 'leaderboard', Width=FILL), Width=FILL),
    label('HelpLabel', '{{playGamesHelp}}', FontSize='12', Width=FILL, HasMargins='True'),
    C('Clock', 'Clock1', TimerEnabled='False', TimerInterval='1000'),
    C('PlayGames', 'PlayGames1', AppId=''), C('Notifier', 'Notifier1')],
   [gdecl('score', num(0)), gdecl('time', num(0)),
    gdecl('leaderboardId', text('CgkI_your_leaderboard_id')),
    gdecl('achievementId', text('CgkI_your_achievement_id')),
    event('PlayGames', 'PlayGames1', 'SignInResult',
          if_(lget('signedIn'),
              set_('Label', 'PlayerLabel', 'Text', join(T('helloPlayer'), text(', '), get(*PG, 'PlayerName'), text('!'))),
              set_('Label', 'PlayerLabel', 'Text', T('notSignedIn'))),
          set_('Button', 'SignInButton', 'Visible', not_(lget('signedIn')))),
    event('Button', 'SignInButton', 'Click', call(*PG, 'SignIn')),
    event('Button', 'TapButton', 'Click',
          if_(eq(gget('time'), num(0)), _stmts([
              gset('score', num(0)), gset('time', num(10)),
              set_('Clock', 'Clock1', 'TimerEnabled', true())])),
          gset('score', add(gget('score'), num(1))),
          set_('Label', 'ScoreLabel', 'Text', gget('score'))),
    event('Clock', 'Clock1', 'Timer',
          gset('time', sub(gget('time'), num(1))),
          set_('Label', 'TimeLabel', 'Text', gget('time')),
          if_(eq(gget('time'), num(0)), _stmts([
              set_('Clock', 'Clock1', 'TimerEnabled', false()),
              if_(get(*PG, 'SignedIn'), _stmts([
                  call(*PG, 'SubmitScore', gget('leaderboardId'), gget('score')),
                  if_(cmp('GTE', gget('score'), num(50)), call(*PG, 'UnlockAchievement', gget('achievementId')))])),
              call('Notifier', 'Notifier1', 'ShowAlert', join(T('yourScore'), text(': '), gget('score')))]))),
    event('Button', 'AchievementsButton', 'Click', call(*PG, 'ShowAchievements')),
    event('Button', 'LeaderboardButton', 'Click', call(*PG, 'ShowLeaderboard', gget('leaderboardId'))),
    event('PlayGames', 'PlayGames1', 'ErrorOccurred', call('Notifier', 'Notifier1', 'ShowAlert', lget('message')))])


# RoboForge Remote: the phone controls a robot in RoboForge Arena and sends its sensors.
# The RoboForge page inside the WebViewer has the joystick and the A-D buttons; the app adds
# tilt, light and shake from the phone sensors through WebViewString (JSON).
RF_URL = 'https://iagolirapasssos.github.io/roboforge-arena/#/remote/'
ex('RoboForgeRemote', 'robots', 'stadia_controller',
   [label('Intro', '{{rfIntro}}', Width=FILL, HasMargins='True', FontSize='14'),
    C(H, 'CodeBar', C('TextBox', 'CodeBox', Hint='{{rfCodeHint}}', NumbersOnly='True', FontSize='18', Width=FILL),
      btn('ConnectButton', 'rfConnect', FontSize='14'), Width=FILL, AlignVertical='2'),
    C('CheckBox', 'TiltBox', Text='{{rfTilt}}', Width=FILL, FontSize='14'),
    C('WebViewer', 'RemoteView', Width=FILL, Height=FILL, HomeUrl=RF_URL),
    C('OrientationSensor', 'OrientationSensor1'),
    C('AccelerometerSensor', 'AccelerometerSensor1'),
    C('LightSensor', 'LightSensor1'),
    C('Clock', 'SendClock', TimerInterval='100')],
   [gdecl('tiltX', num(0)), gdecl('tiltY', num(0)), gdecl('light', num(0)), gdecl('shake', num(0)),
    # after connecting, the explanation is hidden so the joystick and the A-D buttons get the room
    event('Button', 'ConnectButton', 'Click',
          set_('Label', 'Intro', 'Visible', false()),
          call('WebViewer', 'RemoteView', 'GoToUrl', join(text(RF_URL), get('TextBox', 'CodeBox', 'Text')))),
    event('OrientationSensor', 'OrientationSensor1', 'OrientationChanged',
          gset('tiltX', round_(mul(lget('roll'), num(-2)))),
          gset('tiltY', round_(mul(lget('pitch'), num(2))))),
    event('AccelerometerSensor', 'AccelerometerSensor1', 'Shaking', gset('shake', num(100))),
    event('LightSensor', 'LightSensor1', 'LightChanged', gset('light', round_(lget('lux')))),
    event('Clock', 'SendClock', 'Timer',
          set_('WebViewer', 'RemoteView', 'WebViewString',
               join(text('{"tiltX":'), gget('tiltX'), text(',"tiltY":'), gget('tiltY'),
                    text(',"light":'), gget('light'), text(',"shake":'), gget('shake'),
                    choose(get('CheckBox', 'TiltBox', 'Checked'),
                           join(text(',"x":'), gget('tiltX'), text(',"y":'), gget('tiltY')), text('')),
                    text('}'))),
          gset('shake', round_(mul(gget('shake'), num(0.8)))))])


import games  # noqa: E402,F401  complete multi-screen games
