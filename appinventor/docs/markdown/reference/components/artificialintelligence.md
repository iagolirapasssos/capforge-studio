---
layout: documentation
title: Artificial Intelligence
---

[&laquo; Back to index](index.html)
# Artificial Intelligence

Table of Contents:

* [ChatBot](#ChatBot)
* [ImageBot](#ImageBot)

## ChatBot  {#ChatBot}

A chat window that talks to ChatGPT, Claude, Gemini or DeepSeek with the
 developer's own API key.



### Properties  {#ChatBot-Properties}

{:.properties}

{:id="ChatBot.ApiKey" .text} *ApiKey*
: Your API key from the provider (OpenAI, Anthropic, Google AI Studio or DeepSeek).

{:id="ChatBot.BackgroundColor" .color} *BackgroundColor*
: Property for BackgroundColor

{:id="ChatBot.BorderColor" .color} *BorderColor*
: Specifies the color of the `ChatBot`'s border.

{:id="ChatBot.BorderWidth" .number} *BorderWidth*
: Specifies the width of the `ChatBot`'s border, in pixels. 0 means no border.

{:id="ChatBot.BotBubbleColor" .color} *BotBubbleColor*
: The color of the AI's messages.

{:id="ChatBot.BotTextColor" .color} *BotTextColor*
: Property for BotTextColor

{:id="ChatBot.Busy" .boolean .ro .bo} *Busy*
: True while waiting for an answer.

{:id="ChatBot.Conversation" .list .ro .bo} *Conversation*
: The conversation as a list of [role, text] pairs, where role is user or assistant.

{:id="ChatBot.CopiedMessage" .text} *CopiedMessage*
: The short note shown after a text is copied. Empty shows none.

{:id="ChatBot.CopyEnabled" .boolean} *CopyEnabled*
: A long press on a message copies its text.

{:id="ChatBot.CornerRadius" .number} *CornerRadius*
: Specifies the radius of the `ChatBot`'s corners, in pixels. 0 means square corners.

{:id="ChatBot.Elevation" .number} *Elevation*
: Specifies the shadow depth of the `ChatBot`, in pixels. 0 means no shadow.

{:id="ChatBot.FontSize" .number} *FontSize*
: Property for FontSize

{:id="ChatBot.Height" .number .bo} *Height*
: Specifies the `ChatBot`'s vertical height, measured in pixels.

{:id="ChatBot.HeightPercent" .number .wo .bo} *HeightPercent*
: Specifies the `ChatBot`'s vertical height as a percentage
 of the [`Screen`'s `Height`](userinterface.html#Screen.Height).

{:id="ChatBot.Hint" .text} *Hint*
: The words shown in the empty typing box.

{:id="ChatBot.Left" .number} *Left*
: Specifies the position of the Left edge of the component relative to an
 AbsoluteArrangement.

{:id="ChatBot.Model" .text} *Model*
: The model to use. Empty uses the provider's suggested model.

{:id="ChatBot.Provider" .text} *Provider*
: Which AI to use: chatgpt, claude, gemini or deepseek.

{:id="ChatBot.SaveImagesEnabled" .boolean} *SaveImagesEnabled*
: A long press on a picture saves it in the gallery.

{:id="ChatBot.SavedMessage" .text} *SavedMessage*
: The short note shown after a picture is saved. Empty shows none.

{:id="ChatBot.SendButtonText" .text} *SendButtonText*
: The words on the send button.

{:id="ChatBot.ServiceURL" .text} *ServiceURL*
: Another address for the provider's API, such as your own proxy. DEFAULT uses the provider's own address.

{:id="ChatBot.ShowAttachButton" .boolean} *ShowAttachButton*
: Shows the + button that sends a picture from the gallery.

{:id="ChatBot.ShowInput" .boolean} *ShowInput*
: Shows the typing box and the send button.

{:id="ChatBot.ShowTimestamps" .boolean} *ShowTimestamps*
: Shows the time under each message and the date when the day changes.

{:id="ChatBot.System" .text} *System*
: Tells the AI how to behave, for example "You are a friendly math tutor".

{:id="ChatBot.Top" .number} *Top*
: Specifies the position of the Top edge of the component relative to an
 AbsoluteArrangement.

{:id="ChatBot.UserBubbleColor" .color} *UserBubbleColor*
: The color of the person's messages and of the send button.

{:id="ChatBot.UserTextColor" .color} *UserTextColor*
: Property for UserTextColor

{:id="ChatBot.Visible" .boolean} *Visible*
: Specifies whether the `ChatBot` should be visible on the screen.  Value is `true`{:.logic.block}
 if the `ChatBot` is showing and `false`{:.logic.block} if hidden.

{:id="ChatBot.WelcomeMessage" .text} *WelcomeMessage*
: A first message from the AI shown when the chat is empty.

{:id="ChatBot.Width" .number .bo} *Width*
: Specifies the horizontal width of the `ChatBot`, measured in pixels.

{:id="ChatBot.WidthPercent" .number .wo .bo} *WidthPercent*
: Specifies the horizontal width of the `ChatBot` as a percentage
 of the [`Screen`'s `Width`](userinterface.html#Screen.Width).

{:id="ChatBot.ZIndex" .number} *ZIndex*
: Specifies the stacking order of the `ChatBot`. A higher ZIndex is drawn on top where
 components overlap; the same ZIndex keeps the order of the arrangement.

### Events  {#ChatBot-Events}

{:.events}

{:id="ChatBot.ErrorOccurred"} ErrorOccurred(*responseCode*{:.number},*responseText*{:.text})
: Something went wrong, such as a wrong key, no credit left or no internet.

{:id="ChatBot.GotModels"} GotModels(*models*{:.list})
: The list of models arrived.

{:id="ChatBot.GotProviders"} GotProviders(*providers*{:.list})
: The list of providers arrived.

{:id="ChatBot.GotResponse"} GotResponse(*responseText*{:.text})
: The AI answered.

{:id="ChatBot.GotResponseWithImage"} GotResponseWithImage(*responseText*{:.text},*fileName*{:.text})
: The AI made a picture. fileName is where it was saved.

{:id="ChatBot.ImagePicked"} ImagePicked()
: The user picked a picture with the + button or PickImage. It goes with the next message.

{:id="ChatBot.ImageSaved"} ImageSaved(*path*{:.text})
: A picture was saved in the gallery, by a long press on it or by SaveImage. path tells where.

{:id="ChatBot.MessageSent"} MessageSent(*text*{:.text})
: The person sent a message from the box at the bottom.

{:id="ChatBot.TextCopied"} TextCopied(*text*{:.text})
: A text was copied to the clipboard, by a long press on a message or by CopyText.

### Methods  {#ChatBot-Methods}

{:.methods}

{:id="ChatBot.AddMessage" class="method"} <i/> AddMessage(*text*{:.text},*fromUser*{:.boolean})
: Shows a message in the chat without sending it to the AI. Use fromUser true for the right side.

{:id="ChatBot.Converse" class="method"} <i/> Converse(*question*{:.text})
: Sends a question to the AI and shows it in the chat. The answer arrives in GotResponse. The AI remembers the conversation until ResetConversation.

{:id="ChatBot.ConverseWithImage" class="method"} <i/> ConverseWithImage(*question*{:.text},*source*{:.any})
: Sends a question with a picture (an Image, a Canvas or a file path) to the AI. Works with ChatGPT, Claude and Gemini.

{:id="ChatBot.CopyText" class="method"} <i/> CopyText(*text*{:.text})
: Copies a text to the phone's clipboard.

{:id="ChatBot.CreateImage" class="method"} <i/> CreateImage(*description*{:.text})
: Makes a picture from a description. Works when Provider is chatgpt or gemini. The picture arrives in GotResponseWithImage. For more picture options use the ImageBot component.

{:id="ChatBot.GetModels" class="method"} <i/> GetModels()
: Asks the provider which models your key can use. The list arrives in GotModels. Without an ApiKey it lists the suggested models.

{:id="ChatBot.GetProviders" class="method"} <i/> GetProviders()
: Lists the providers: chatgpt, claude, gemini and deepseek. The list arrives in GotProviders.

{:id="ChatBot.PickImage" class="method"} <i/> PickImage()
: Opens the phone's gallery so the user can pick a picture to send with the next message, like the + button.

{:id="ChatBot.ResetConversation" class="method"} <i/> ResetConversation()
: Clears the chat and makes the AI forget the conversation.

{:id="ChatBot.SaveImage" class="method"} <i/> SaveImage(*path*{:.text})
: Saves a picture (a file path, such as the fileName of GotResponseWithImage) in the phone's gallery. ImageSaved tells where.

{:id="ChatBot.Send" class="method"} <i/> Send()
: Sends what is typed in the box, like pressing the button.

{:id="ChatBot.SuggestedModels" class="method returns list"} <i/> SuggestedModels(*provider*{:.text})
: The suggested models for a provider, the first being the one used when Model is empty.

## ImageBot  {#ImageBot}

The ImageBot makes and edits pictures with the newest image models: OpenAI's gpt-image
 models and Google's Gemini image models (Nano Banana). It uses your own API key, set in
 the ApiKey property, and calls the provider straight from the phone.



### Properties  {#ImageBot-Properties}

{:.properties}

{:id="ImageBot.ApiKey" .text .do} *ApiKey*
: Your API key from OpenAI (for gpt-image models) or Google AI Studio (for Gemini models).
 Anyone who opens the app file can read it, so use a key with a spending limit.

{:id="ImageBot.Busy" .boolean .ro .bo} *Busy*
: True while a picture is being made.

{:id="ImageBot.InvertMask" .boolean} *InvertMask*
: When true, the painted (not transparent) parts of the mask are the parts that change
 in EditImageWithMask. When false, the transparent parts change.

{:id="ImageBot.Model" .text} *Model*
: The picture model to use.

{:id="ImageBot.Provider" .text .ro .bo} *Provider*
: Who serves the chosen model: chatgpt or gemini.

{:id="ImageBot.ResponseText" .text .ro .bo} *ResponseText*
: Any text the model sent with the last picture, such as the prompt it really used.

{:id="ImageBot.ServiceURL" .text} *ServiceURL*
: Another address for the provider, such as a company proxy. Leave it empty to call
 OpenAI or Google directly.

{:id="ImageBot.Size" .text} *Size*
: The size or shape of the picture.

### Events  {#ImageBot-Events}

{:.events}

{:id="ImageBot.ErrorOccurred"} ErrorOccurred(*responseCode*{:.number},*responseText*{:.text})
: Runs when something goes wrong, such as a missing key or a refused request.

{:id="ImageBot.ImageCreated"} ImageCreated(*fileName*{:.text})
: Runs when a new picture is ready.

{:id="ImageBot.ImageEdited"} ImageEdited(*fileName*{:.text})
: Runs when an edited picture is ready.

### Methods  {#ImageBot-Methods}

{:.methods}

{:id="ImageBot.CreateImage" class="method"} <i/> CreateImage(*description*{:.text})
: Makes a picture from a description.

{:id="ImageBot.EditImage" class="method"} <i/> EditImage(*source*{:.any},*description*{:.text})
: Changes a picture following a description. The source can be a Canvas, an Image, or
 the path of a picture file.

{:id="ImageBot.EditImageWithMask" class="method"} <i/> EditImageWithMask(*imageSource*{:.any},*maskSource*{:.any},*prompt*{:.text})
: Changes only part of a picture. The mask marks the part to change (see InvertMask).
 Gemini models do not take a mask, so they change the picture as a whole.

{:id="ImageBot.ImageModels" class="method returns list"} <i/> ImageModels()
: The picture models you can choose from.
