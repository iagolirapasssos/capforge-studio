// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 CapForge Studio
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime;

import android.os.Handler;
import android.os.Looper;

import com.google.appinventor.components.annotations.DesignerComponent;
import com.google.appinventor.components.annotations.DesignerProperty;
import com.google.appinventor.components.annotations.PropertyCategory;
import com.google.appinventor.components.annotations.SimpleEvent;
import com.google.appinventor.components.annotations.SimpleFunction;
import com.google.appinventor.components.annotations.SimpleObject;
import com.google.appinventor.components.annotations.SimpleProperty;
import com.google.appinventor.components.common.ComponentCategory;
import com.google.appinventor.components.common.PropertyTypeConstants;
import com.google.appinventor.components.common.YaVersion;

import java.util.List;

/**
 * Controls an Arduino board over Bluetooth with the Firmata protocol. Load the StandardFirmata
 * sketch (Arduino IDE: File, Examples, Firmata, StandardFirmata) with the baud rate of the
 * Bluetooth module (57600 by default; HC-05 and HC-06 often use 9600), connect the module to
 * RX and TX, and pair it with the phone.
 */
@DesignerComponent(version = YaVersion.ARDUINO_COMPONENT_VERSION,
    description = "Blocks for an Arduino board, over Bluetooth with the Firmata protocol: "
        + "turn pins on and off, read buttons and sensors, dim LEDs with PWM and move servos, "
        + "with no Arduino code to write. On the Arduino, load the StandardFirmata example "
        + "(Arduino IDE: File, Examples, Firmata) with the baud rate of your Bluetooth module, "
        + "and pick the module's BluetoothClient here.",
    category = ComponentCategory.EXPERIMENTAL,
    nonVisible = true,
    iconName = "images/arduino.svg")
@SimpleObject
public class Arduino extends AndroidNonvisibleComponent
    implements BluetoothConnectionListener, Deleteable, OnDestroyListener {

  // Firmata commands.
  private static final int DIGITAL_MESSAGE = 0x90;
  private static final int ANALOG_MESSAGE = 0xE0;
  private static final int REPORT_ANALOG = 0xC0;
  private static final int REPORT_DIGITAL = 0xD0;
  private static final int SET_PIN_MODE = 0xF4;
  private static final int SET_DIGITAL_PIN_VALUE = 0xF5;
  private static final int REPORT_VERSION = 0xF9;
  private static final int SYSTEM_RESET = 0xFF;
  private static final int START_SYSEX = 0xF0;
  private static final int END_SYSEX = 0xF7;
  private static final int EXTENDED_ANALOG = 0x6F;
  private static final int SAMPLING_INTERVAL = 0x7A;
  private static final int SERVO_CONFIG = 0x70;

  private BluetoothClient bluetooth;
  private final Handler handler = new Handler(Looper.getMainLooper());
  private final int[] digitalOut = new int[16];   // the last value sent to each port
  private final int[] digitalIn = new int[16];    // the last value read from each port
  private final int[] analogIn = new int[16];
  private final boolean[] reportedPorts = new boolean[16];
  private int pollInterval = 30;
  private int samplingInterval = 50;
  private boolean polling = false;
  private final byte[] message = new byte[3];
  private int messageLength = 0;
  private int command = 0;
  private boolean inSysex = false;
  private int majorVersion = 0;
  private int minorVersion = 0;

  private final Runnable poll = new Runnable() {
    @Override
    public void run() {
      if (!polling) {
        return;
      }
      readIncoming();
      handler.postDelayed(this, pollInterval);
    }
  };

  public Arduino(ComponentContainer container) {
    super(container.$form());
    form.registerForOnDestroy(this);
    for (int i = 0; i < analogIn.length; i++) {
      analogIn[i] = -1;
    }
  }

  // ------------------------------------------------------------ Bluetooth

  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "The BluetoothClient that talks to the Arduino's Bluetooth module.")
  public BluetoothClient BluetoothClient() {
    return bluetooth;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_BLUETOOTHCLIENT,
      defaultValue = "")
  @SimpleProperty
  public void BluetoothClient(BluetoothClient client) {
    if (bluetooth != null) {
      bluetooth.removeBluetoothConnectionListener(this);
      bluetooth.detachComponent(this);
      bluetooth = null;
      stopPolling();
    }
    if (client != null) {
      bluetooth = client;
      bluetooth.attachComponent(this, null);
      bluetooth.addBluetoothConnectionListener(this);
      if (bluetooth.IsConnected()) {
        afterConnect(bluetooth);
      }
    }
  }

  @Override
  public void afterConnect(BluetoothConnectionBase connection) {
    for (int i = 0; i < reportedPorts.length; i++) {
      reportedPorts[i] = false;
    }
    send(new int[] {REPORT_VERSION});
    sendSamplingInterval();
    startPolling();
  }

  @Override
  public void beforeDisconnect(BluetoothConnectionBase connection) {
    stopPolling();
  }

  private void startPolling() {
    if (!polling) {
      polling = true;
      handler.postDelayed(poll, pollInterval);
    }
  }

  private void stopPolling() {
    polling = false;
    handler.removeCallbacks(poll);
  }

  private boolean ready(String function) {
    if (bluetooth == null) {
      ErrorOccurred(function, "Set the BluetoothClient of the Arduino in the Designer.");
      return false;
    }
    if (!bluetooth.IsConnected()) {
      ErrorOccurred(function, "The BluetoothClient is not connected to the Arduino.");
      return false;
    }
    return true;
  }

  private void send(int[] values) {
    byte[] bytes = new byte[values.length];
    for (int i = 0; i < values.length; i++) {
      bytes[i] = (byte) values[i];
    }
    bluetooth.write("Arduino", bytes);
  }

  private void sendSamplingInterval() {
    send(new int[] {START_SYSEX, SAMPLING_INTERVAL, samplingInterval & 0x7F,
        (samplingInterval >> 7) & 0x7F, END_SYSEX});
  }

  // ------------------------------------------------------------ Reading

  private void readIncoming() {
    if (bluetooth == null || !bluetooth.IsConnected()) {
      return;
    }
    int n;
    try {
      n = bluetooth.BytesAvailableToReceive();
    } catch (RuntimeException e) {
      return;
    }
    if (n <= 0) {
      return;
    }
    byte[] bytes = bluetooth.read("Arduino", Math.min(n, 1024));
    for (byte b : bytes) {
      parse(b & 0xFF);
    }
  }

  private void parse(int b) {
    if (inSysex) {
      if (b == END_SYSEX) {
        inSysex = false;
      }
      return;
    }
    if (b >= 0x80) {
      // A new command.
      if (b == START_SYSEX) {
        inSysex = true;
        return;
      }
      command = b;
      messageLength = 0;
      return;
    }
    if (command == 0) {
      return;
    }
    message[messageLength++] = (byte) b;
    int type = command < 0xF0 ? command & 0xF0 : command;
    if (messageLength < 2) {
      return;
    }
    int value = (message[0] & 0x7F) | ((message[1] & 0x7F) << 7);
    if (type == ANALOG_MESSAGE) {
      int pin = command & 0x0F;
      if (analogIn[pin] != value) {
        analogIn[pin] = value;
        AnalogChanged(pin, value);
      }
    } else if (type == DIGITAL_MESSAGE) {
      int port = command & 0x0F;
      int old = digitalIn[port];
      digitalIn[port] = value;
      for (int bit = 0; bit < 8; bit++) {
        int mask = 1 << bit;
        if ((old & mask) != (value & mask) || !reportedPorts[port]) {
          DigitalChanged(port * 8 + bit, (value & mask) != 0);
        }
      }
      reportedPorts[port] = true;
    } else if (type == REPORT_VERSION) {
      majorVersion = message[0];
      minorVersion = message[1];
      Connected(majorVersion + "." + minorVersion);
    }
    messageLength = 0;
  }

  // ------------------------------------------------------------ Properties

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_NON_NEGATIVE_INTEGER,
      defaultValue = "50")
  @SimpleProperty(description = "How often, in milliseconds, the Arduino sends the values of "
      + "the pins that are being read.")
  public void SamplingInterval(int ms) {
    samplingInterval = Math.max(10, Math.min(16383, ms));
    if (bluetooth != null && bluetooth.IsConnected()) {
      sendSamplingInterval();
    }
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR)
  public int SamplingInterval() {
    return samplingInterval;
  }

  @SimpleProperty(category = PropertyCategory.BEHAVIOR,
      description = "The Firmata version of the Arduino, such as 2.5, after it connects.")
  public String FirmataVersion() {
    return majorVersion == 0 && minorVersion == 0 ? "" : majorVersion + "." + minorVersion;
  }

  // ------------------------------------------------------------ Pins

  @SimpleFunction(description = "Sets what a pin does: INPUT, OUTPUT, INPUT_PULLUP, PWM, "
      + "SERVO or ANALOG.")
  public void PinMode(int pin, String mode) {
    if (!ready("PinMode")) {
      return;
    }
    String m = mode == null ? "" : mode.trim().toUpperCase();
    int code;
    switch (m) {
      case "INPUT": code = 0; break;
      case "OUTPUT": code = 1; break;
      case "ANALOG": code = 2; break;
      case "PWM": code = 3; break;
      case "SERVO": code = 4; break;
      case "INPUT_PULLUP": case "PULLUP": code = 0x0B; break;
      default:
        ErrorOccurred("PinMode", "Unknown mode " + mode
            + ". Use INPUT, OUTPUT, INPUT_PULLUP, PWM, SERVO or ANALOG.");
        return;
    }
    send(new int[] {SET_PIN_MODE, pin & 0x7F, code});
  }

  @SimpleFunction(description = "Turns a digital pin on (true, 5 V) or off (false). The pin "
      + "becomes an OUTPUT.")
  public void DigitalWrite(int pin, boolean on) {
    if (!ready("DigitalWrite")) {
      return;
    }
    send(new int[] {SET_PIN_MODE, pin & 0x7F, 1});
    send(new int[] {SET_DIGITAL_PIN_VALUE, pin & 0x7F, on ? 1 : 0});
    // Older Firmata versions only know the port message.
    int port = (pin >> 3) & 0x0F;
    int mask = 1 << (pin & 7);
    digitalOut[port] = on ? digitalOut[port] | mask : digitalOut[port] & ~mask;
    send(new int[] {DIGITAL_MESSAGE | port, digitalOut[port] & 0x7F, (digitalOut[port] >> 7) & 0x7F});
  }

  @SimpleFunction(description = "Sets a PWM pin (marked ~ on the board) from 0 (off) to 255 "
      + "(full), to dim an LED or change a motor's speed.")
  public void AnalogWrite(int pin, int value) {
    if (!ready("AnalogWrite")) {
      return;
    }
    send(new int[] {SET_PIN_MODE, pin & 0x7F, 3});
    writeAnalog(pin, Math.max(0, Math.min(255, value)));
  }

  private void writeAnalog(int pin, int value) {
    if (pin < 16 && value < 16384) {
      send(new int[] {ANALOG_MESSAGE | pin, value & 0x7F, (value >> 7) & 0x7F});
    } else {
      send(new int[] {START_SYSEX, EXTENDED_ANALOG, pin & 0x7F, value & 0x7F,
          (value >> 7) & 0x7F, (value >> 14) & 0x7F, END_SYSEX});
    }
  }

  @SimpleFunction(description = "Moves a servo on the pin to an angle from 0 to 180 degrees.")
  public void ServoWrite(int pin, int angle) {
    if (!ready("ServoWrite")) {
      return;
    }
    // Pulse width 544 to 2400 microseconds, as the Arduino Servo library uses.
    send(new int[] {START_SYSEX, SERVO_CONFIG, pin & 0x7F, 544 & 0x7F, (544 >> 7) & 0x7F,
        2400 & 0x7F, (2400 >> 7) & 0x7F, END_SYSEX});
    send(new int[] {SET_PIN_MODE, pin & 0x7F, 4});
    writeAnalog(pin, Math.max(0, Math.min(180, angle)));
  }

  @SimpleFunction(description = "Starts or stops reading an analog pin (A0 is 0, A1 is 1...). "
      + "Its value, from 0 to 1023, comes in AnalogChanged.")
  public void ReadAnalog(int analogPin, boolean enabled) {
    if (!ready("ReadAnalog")) {
      return;
    }
    send(new int[] {REPORT_ANALOG | (analogPin & 0x0F), enabled ? 1 : 0});
  }

  @SimpleFunction(description = "Starts or stops reading a digital pin, such as a button. Its "
      + "value comes in DigitalChanged when it changes. pullUp turns on the pin's own resistor, "
      + "so a button can go straight to GND.")
  public void ReadDigital(int pin, boolean enabled, boolean pullUp) {
    if (!ready("ReadDigital")) {
      return;
    }
    if (enabled) {
      send(new int[] {SET_PIN_MODE, pin & 0x7F, pullUp ? 0x0B : 0});
    }
    int port = (pin >> 3) & 0x0F;
    send(new int[] {REPORT_DIGITAL | port, enabled ? 1 : 0});
  }

  @SimpleFunction(description = "The last value read from an analog pin, from 0 to 1023, or -1 "
      + "before the first reading.")
  public int AnalogValue(int analogPin) {
    return analogIn[analogPin & 0x0F];
  }

  @SimpleFunction(description = "The last value read from a digital pin: true for HIGH.")
  public boolean DigitalValue(int pin) {
    return (digitalIn[(pin >> 3) & 0x0F] & (1 << (pin & 7))) != 0;
  }

  @SimpleFunction(description = "Puts every pin of the Arduino back as it starts.")
  public void Reset() {
    if (!ready("Reset")) {
      return;
    }
    send(new int[] {SYSTEM_RESET});
    for (int i = 0; i < digitalOut.length; i++) {
      digitalOut[i] = 0;
    }
  }

  // ------------------------------------------------------------ Events

  @SimpleEvent(description = "The Arduino answered with its Firmata version, such as 2.5.")
  public void Connected(String firmataVersion) {
    EventDispatcher.dispatchEvent(this, "Connected", firmataVersion);
  }

  @SimpleEvent(description = "An analog pin that is being read has a new value, from 0 to 1023.")
  public void AnalogChanged(int analogPin, int value) {
    EventDispatcher.dispatchEvent(this, "AnalogChanged", analogPin, value);
  }

  @SimpleEvent(description = "A digital pin that is being read changed: true is HIGH.")
  public void DigitalChanged(int pin, boolean value) {
    EventDispatcher.dispatchEvent(this, "DigitalChanged", pin, value);
  }

  @SimpleEvent(description = "Something went wrong, for example the Bluetooth is not connected.")
  public void ErrorOccurred(String function, String message) {
    EventDispatcher.dispatchEvent(this, "ErrorOccurred", function, message);
  }

  @Override
  public void onDelete() {
    stopPolling();
    if (bluetooth != null) {
      bluetooth.removeBluetoothConnectionListener(this);
      bluetooth.detachComponent(this);
    }
  }

  @Override
  public void onDestroy() {
    onDelete();
  }
}
