---
layout: documentation
title: Experimental
---

[&laquo; Back to index](index.html)
# Experimental

Table of Contents:

* [ChatBot](#ChatBot)
* [ImageBot](#ImageBot)

## ChatBot  {#ChatBot}

The ChatBot component is a non-visible component for chatting with an AI
 chatbot. This version uses a proxy run by MIT that in turn uses the ChatGPT
 generative large language model.



### Properties  {#ChatBot-Properties}

{:.properties}

{:id="ChatBot.ApiKey" .text} *ApiKey*
: An ApiKey for ChatGPT. User supplied. If provided, we will use it instead of the
 API key embedded in the chat proxy service.

 Note: We do not provide this as a DesignerProperty, it should be stored using the
 blocks, preferably using the Obfuscated Text block to provide some protection
 (not perfect protection) of the key embedded in a packaged app.

{:id="ChatBot.Model" .text} *Model*
: Set the name of the model to use. See https://appinv.us/chatbot for the current list of supported models. Leaving this blank will result in the default model set by the provider being used

{:id="ChatBot.Provider" .text} *Provider*
: Set the name of the provider to use. See https://appinv.us/chatbot for the current list of supported providers.

{:id="ChatBot.ServiceURL" .text} *ServiceURL*
: Set the ChatBot service URL. A setting of "DEFAULT" means that the
 MIT server will be used.

{:id="ChatBot.System" .text} *System*
: The "System" value given to ChatGPT. It is used to set the tone of a conversation. For example: "You are a funny person."

{:id="ChatBot.Token" .text .wo} *Token*
: The MIT Access token to use. MIT App Inventor will automatically fill this
 value in. You should not need to change it.

### Events  {#ChatBot-Events}

{:.events}

{:id="ChatBot.ErrorOccurred"} ErrorOccurred(*responseCode*{:.number},*responseText*{:.text})
: The ErrorOccurred event will be run when an error occurs during
 processing, such as if your you are over usage quota, or some
 other error signaled by ChatGPT or PaLM. See
 https://appinv.us/chatbot for current information.

{:id="ChatBot.GotModels"} GotModels(*models*{:.list})
: Event fired when models list is fetched.

{:id="ChatBot.GotProviders"} GotProviders(*providers*{:.list})
: Event fired when providers list is fetched.

{:id="ChatBot.GotResponse"} GotResponse(*responseText*{:.text})
: Event indicating that a request has finished and has returned data (output from ChatBot).

{:id="ChatBot.GotResponseWithImage"} GotResponseWithImage(*responseText*{:.text},*fileName*{:.text})
: Event indicating that we have received a response from the chatbot proxy which
 includes an Image and possibly text to go with it.

### Methods  {#ChatBot-Methods}

{:.methods}

{:id="ChatBot.Converse" class="method"} <i/> Converse(*question*{:.text})
: Ask a question of the Chat Bot. Successive calls will remember information from earlier in the conversation. Use the "ResetConversation" function to reset for a new conversation.

{:id="ChatBot.ConverseWithImage" class="method"} <i/> ConverseWithImage(*question*{:.text},*source*{:.any})
: Ask a question of the Chat Bot using an Image. Successive calls will remember information from earlier in the conversation. Use the "ResetConversation" function to reset for a new conversation.

{:id="ChatBot.CreateImage" class="method"} <i/> CreateImage(*description*{:.text})
: Create an Image. Note: Only Gemini is currently supported. Do not specify a model in order to get the most up-to-date model to use.

{:id="ChatBot.GetModels" class="method"} <i/> GetModels()
: Get the list of available models.

{:id="ChatBot.GetProviders" class="method"} <i/> GetProviders()
: Get the list of available providers.

{:id="ChatBot.ResetConversation" class="method"} <i/> ResetConversation()
: Reset the current conversation, Chat bot will forget any previous conversation when responding in the future.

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
