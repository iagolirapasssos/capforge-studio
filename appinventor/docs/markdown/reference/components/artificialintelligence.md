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

{:id="ChatBot.SendButtonText" .text} *SendButtonText*
: The words on the send button.

{:id="ChatBot.ServiceURL" .text} *ServiceURL*
: Another address for the provider's API, such as your own proxy. DEFAULT uses the provider's own address.

{:id="ChatBot.ShowInput" .boolean} *ShowInput*
: Shows the typing box and the send button.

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

{:id="ChatBot.MessageSent"} MessageSent(*text*{:.text})
: The person sent a message from the box at the bottom.

### Methods  {#ChatBot-Methods}

{:.methods}

{:id="ChatBot.AddMessage" class="method"} <i/> AddMessage(*text*{:.text},*fromUser*{:.boolean})
: Shows a message in the chat without sending it to the AI. Use fromUser true for the right side.

{:id="ChatBot.Converse" class="method"} <i/> Converse(*question*{:.text})
: Sends a question to the AI and shows it in the chat. The answer arrives in GotResponse. The AI remembers the conversation until ResetConversation.

{:id="ChatBot.ConverseWithImage" class="method"} <i/> ConverseWithImage(*question*{:.text},*source*{:.any})
: Sends a question with a picture (an Image, a Canvas or a file path) to the AI. Works with ChatGPT, Claude and Gemini.

{:id="ChatBot.CreateImage" class="method"} <i/> CreateImage(*description*{:.text})
: Makes a picture from a description. Works when Provider is chatgpt or gemini. The picture arrives in GotResponseWithImage. For more picture options use the ImageBot component.

{:id="ChatBot.GetModels" class="method"} <i/> GetModels()
: Asks the provider which models your key can use. The list arrives in GotModels. Without an ApiKey it lists the suggested models.

{:id="ChatBot.GetProviders" class="method"} <i/> GetProviders()
: Lists the providers: chatgpt, claude, gemini and deepseek. The list arrives in GotProviders.

{:id="ChatBot.ResetConversation" class="method"} <i/> ResetConversation()
: Clears the chat and makes the AI forget the conversation.

{:id="ChatBot.Send" class="method"} <i/> Send()
: Sends what is typed in the box, like pressing the button.

{:id="ChatBot.SuggestedModels" class="method returns list"} <i/> SuggestedModels(*provider*{:.text})
: The suggested models for a provider, the first being the one used when Model is empty.

## ImageBot  {#ImageBot}

The ImageBot is a non-visible component that uses DALL-E 2 to create and edit images. You must
 supply your own OpenAI API key for this component by setting its ApiKey property in the blocks.



### Properties  {#ImageBot-Properties}

{:.properties}

{:id="ImageBot.ApiKey" .text .wo} *ApiKey*
: Specifies the ApiKey used to authenticate with the ImageBot.

{:id="ImageBot.InvertMask" .boolean} *InvertMask*
: Specifies whether the mask used for editing should have its alpha channel inverted.

{:id="ImageBot.Size" .number} *Size*
: Specifies the size of the generated image. Can be one of 256, 512, or 1024.

{:id="ImageBot.Token" .text .wo} *Token*
: The MIT Access token to use. MIT App Inventor will automatically fill this
 value in. You should not need to change it.

### Events  {#ImageBot-Events}

{:.events}

{:id="ImageBot.ErrorOccurred"} ErrorOccurred(*responseCode*{:.number},*responseText*{:.text})
: The ErrorOccurred event will be run when an error occurs during processing, such as if you
 forget to provide an API key or the server is overloaded.

{:id="ImageBot.ImageCreated"} ImageCreated(*fileName*{:.text})
: The ImageCreated event will be run when the ImageBot successfully creates an image.

{:id="ImageBot.ImageEdited"} ImageEdited(*fileName*{:.text})
: The ImageCreated event will be run when the ImageBot successfully edits an image.

### Methods  {#ImageBot-Methods}

{:.methods}

{:id="ImageBot.CreateImage" class="method"} <i/> CreateImage(*description*{:.text})
: Create an image using the given description.

{:id="ImageBot.EditImageWithMask" class="method"} <i/> EditImageWithMask(*imageSource*{:.any},*maskSource*{:.any},*prompt*{:.text})
: Edit the imageSource using the given description. The editable area of the image should be
 indicated by the maskSource. The sources can be a Canvas, an Image, or a string
 representing the path to a file.
