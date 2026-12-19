---
layout: documentation
title: Experimental
---

[&laquo; Back to index](index.html)
# Experimental

Table of Contents:

* [Arduino](#Arduino)

## Arduino  {#Arduino}

Controls an Arduino board over Bluetooth with the Firmata protocol. Load the StandardFirmata
 sketch (Arduino IDE: File, Examples, Firmata, StandardFirmata) with the baud rate of the
 Bluetooth module (57600 by default; HC-05 and HC-06 often use 9600), connect the module to
 RX and TX, and pair it with the phone.



### Properties  {#Arduino-Properties}

{:.properties}

{:id="Arduino.BluetoothClient" .component} *BluetoothClient*
: The BluetoothClient that talks to the Arduino's Bluetooth module.

{:id="Arduino.FirmataVersion" .text .ro .bo} *FirmataVersion*
: The Firmata version of the Arduino, such as 2.5, after it connects.

{:id="Arduino.SamplingInterval" .number} *SamplingInterval*
: How often, in milliseconds, the Arduino sends the values of the pins that are being read.

### Events  {#Arduino-Events}

{:.events}

{:id="Arduino.AnalogChanged"} AnalogChanged(*analogPin*{:.number},*value*{:.number})
: An analog pin that is being read has a new value, from 0 to 1023.

{:id="Arduino.Connected"} Connected(*firmataVersion*{:.text})
: The Arduino answered with its Firmata version, such as 2.5.

{:id="Arduino.DigitalChanged"} DigitalChanged(*pin*{:.number},*value*{:.boolean})
: A digital pin that is being read changed: true is HIGH.

{:id="Arduino.ErrorOccurred"} ErrorOccurred(*function*{:.text},*message*{:.text})
: Something went wrong, for example the Bluetooth is not connected.

### Methods  {#Arduino-Methods}

{:.methods}

{:id="Arduino.AnalogValue" class="method returns number"} <i/> AnalogValue(*analogPin*{:.number})
: The last value read from an analog pin, from 0 to 1023, or -1 before the first reading.

{:id="Arduino.AnalogWrite" class="method"} <i/> AnalogWrite(*pin*{:.number},*value*{:.number})
: Sets a PWM pin (marked ~ on the board) from 0 (off) to 255 (full), to dim an LED or change a motor's speed.

{:id="Arduino.DigitalValue" class="method returns boolean"} <i/> DigitalValue(*pin*{:.number})
: The last value read from a digital pin: true for HIGH.

{:id="Arduino.DigitalWrite" class="method"} <i/> DigitalWrite(*pin*{:.number},*on*{:.boolean})
: Turns a digital pin on (true, 5 V) or off (false). The pin becomes an OUTPUT.

{:id="Arduino.PinMode" class="method"} <i/> PinMode(*pin*{:.number},*mode*{:.text})
: Sets what a pin does: INPUT, OUTPUT, INPUT_PULLUP, PWM, SERVO or ANALOG.

{:id="Arduino.ReadAnalog" class="method"} <i/> ReadAnalog(*analogPin*{:.number},*enabled*{:.boolean})
: Starts or stops reading an analog pin (A0 is 0, A1 is 1...). Its value, from 0 to 1023, comes in AnalogChanged.

{:id="Arduino.ReadDigital" class="method"} <i/> ReadDigital(*pin*{:.number},*enabled*{:.boolean},*pullUp*{:.boolean})
: Starts or stops reading a digital pin, such as a button. Its value comes in DigitalChanged when it changes. pullUp turns on the pin's own resistor, so a button can go straight to GND.

{:id="Arduino.Reset" class="method"} <i/> Reset()
: Puts every pin of the Arduino back as it starts.

{:id="Arduino.ServoWrite" class="method"} <i/> ServoWrite(*pin*{:.number},*angle*{:.number})
: Moves a servo on the pin to an angle from 0 to 180 degrees.
