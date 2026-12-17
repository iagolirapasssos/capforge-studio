---
layout: documentation
title: Computer Vision
---

[&laquo; Back to index](index.html)
# Computer Vision

Table of Contents:

* [BarcodeDetector](#BarcodeDetector)
* [FaceDetector](#FaceDetector)
* [ImageLabeler](#ImageLabeler)
* [TextRecognizer](#TextRecognizer)

## BarcodeDetector  {#BarcodeDetector}

Reads QR codes and barcodes in a picture, on the phone.



### Properties  {#BarcodeDetector-Properties}

{:.properties}
None


### Events  {#BarcodeDetector-Events}

{:.events}

{:id="BarcodeDetector.BarcodesDetected"} BarcodesDetected(*values*{:.list},*formats*{:.list},*codes*{:.list})
: The codes found in the picture.

{:id="BarcodeDetector.ErrorOccurred"} ErrorOccurred(*message*{:.text})
: Runs when a picture could not be read or analyzed, and in the Companion, where Computer
 Vision does not work because Google ML Kit comes only with the built app.

### Methods  {#BarcodeDetector-Methods}

{:.methods}

{:id="BarcodeDetector.Detect" class="method"} <i/> Detect(*image*{:.text})
: Reads the codes in a picture. The result comes in BarcodesDetected.

## FaceDetector  {#FaceDetector}

Finds faces in a picture, on the phone.



### Properties  {#FaceDetector-Properties}

{:.properties}

{:id="FaceDetector.Accurate" .boolean} *Accurate*
: When true, the search is slower but finds more faces and places them better.

### Events  {#FaceDetector-Events}

{:.events}

{:id="FaceDetector.ErrorOccurred"} ErrorOccurred(*message*{:.text})
: Runs when a picture could not be read or analyzed, and in the Companion, where Computer
 Vision does not work because Google ML Kit comes only with the built app.

{:id="FaceDetector.FacesDetected"} FacesDetected(*count*{:.number},*faces*{:.list})
: The faces found in the picture.

### Methods  {#FaceDetector-Methods}

{:.methods}

{:id="FaceDetector.Detect" class="method"} <i/> Detect(*image*{:.text})
: Finds the faces in a picture. The result comes in FacesDetected.

## ImageLabeler  {#ImageLabeler}

Says what is in a picture, on the phone.



### Properties  {#ImageLabeler-Properties}

{:.properties}

{:id="ImageLabeler.MaxResults" .number} *MaxResults*
: The most labels to give. 0 gives all of them.

{:id="ImageLabeler.MinConfidence" .number} *MinConfidence*
: Labels with less confidence than this (from 0 to 1) are left out.

### Events  {#ImageLabeler-Events}

{:.events}

{:id="ImageLabeler.ErrorOccurred"} ErrorOccurred(*message*{:.text})
: Runs when a picture could not be read or analyzed, and in the Companion, where Computer
 Vision does not work because Google ML Kit comes only with the built app.

{:id="ImageLabeler.LabelsReceived"} LabelsReceived(*labels*{:.list},*confidences*{:.list})
: What is in the picture.

### Methods  {#ImageLabeler-Methods}

{:.methods}

{:id="ImageLabeler.Label" class="method"} <i/> Label(*image*{:.text})
: Says what is in a picture. The result comes in LabelsReceived.

## TextRecognizer  {#TextRecognizer}

Reads printed text (Latin letters) in a picture, on the phone.



### Properties  {#TextRecognizer-Properties}

{:.properties}
None


### Events  {#TextRecognizer-Events}

{:.events}

{:id="TextRecognizer.ErrorOccurred"} ErrorOccurred(*message*{:.text})
: Runs when a picture could not be read or analyzed, and in the Companion, where Computer
 Vision does not work because Google ML Kit comes only with the built app.

{:id="TextRecognizer.TextRecognized"} TextRecognized(*text*{:.text},*blocks*{:.list})
: The text found in the picture.

### Methods  {#TextRecognizer-Methods}

{:.methods}

{:id="TextRecognizer.Recognize" class="method"} <i/> Recognize(*image*{:.text})
: Reads the text in a picture. The result comes in TextRecognized.
