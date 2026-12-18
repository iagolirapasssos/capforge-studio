---
layout: documentation
title: Layout
---

[&laquo; Back to index](index.html)
# Layout

Table of Contents:

* [AbsoluteArrangement](#AbsoluteArrangement)
* [CardView](#CardView)
* [DynamicComponents](#DynamicComponents)
* [HorizontalArrangement](#HorizontalArrangement)
* [HorizontalScrollArrangement](#HorizontalScrollArrangement)
* [TableArrangement](#TableArrangement)
* [VerticalArrangement](#VerticalArrangement)
* [VerticalScrollArrangement](#VerticalScrollArrangement)

## AbsoluteArrangement  {#AbsoluteArrangement}

Container for components that arranges them absolutely.



### Properties  {#AbsoluteArrangement-Properties}

{:.properties}

{:id="AbsoluteArrangement.BackgroundColor" .color} *BackgroundColor*
: Specifies the button's background color as an alpha-red-green-blue integer.
 If the parameter is [`Component`'s `COLOR`](#Component.COLOR), the original beveling is
 restored. If an Image has been set, the color change will not be visible
 until the Image is removed.

{:id="AbsoluteArrangement.BorderColor" .color} *BorderColor*
: Specifies the color of the `AbsoluteArrangement`'s border.

{:id="AbsoluteArrangement.BorderWidth" .number} *BorderWidth*
: Specifies the width of the `AbsoluteArrangement`'s border, in pixels. 0 means no border.

{:id="AbsoluteArrangement.CornerRadius" .number} *CornerRadius*
: Specifies the radius of the `AbsoluteArrangement`'s corners, in pixels. 0 means square corners.

{:id="AbsoluteArrangement.Elevation" .number} *Elevation*
: Specifies the shadow depth of the `AbsoluteArrangement`, in pixels. 0 means no shadow.

{:id="AbsoluteArrangement.Height" .number .bo} *Height*
: Specifies the `AbsoluteArrangement`'s vertical height, measured in pixels.

{:id="AbsoluteArrangement.HeightPercent" .number .wo .bo} *HeightPercent*
: Specifies the `AbsoluteArrangement`'s vertical height as a percentage
 of the [`Screen`'s `Height`](userinterface.html#Screen.Height).

{:id="AbsoluteArrangement.Image" .text} *Image*
: Specifies the path of the button's image.

{:id="AbsoluteArrangement.Left" .number} *Left*
: Specifies the position of the Left edge of the component relative to an
 AbsoluteArrangement.

{:id="AbsoluteArrangement.Top" .number} *Top*
: Specifies the position of the Top edge of the component relative to an
 AbsoluteArrangement.

{:id="AbsoluteArrangement.Visible" .boolean} *Visible*
: Specifies whether the `AbsoluteArrangement` should be visible on the screen.  Value is `true`{:.logic.block}
 if the `AbsoluteArrangement` is showing and `false`{:.logic.block} if hidden.

{:id="AbsoluteArrangement.Width" .number .bo} *Width*
: Specifies the horizontal width of the `AbsoluteArrangement`, measured in pixels.

{:id="AbsoluteArrangement.WidthPercent" .number .wo .bo} *WidthPercent*
: Specifies the horizontal width of the `AbsoluteArrangement` as a percentage
 of the [`Screen`'s `Width`](userinterface.html#Screen.Width).

{:id="AbsoluteArrangement.ZIndex" .number} *ZIndex*
: Specifies the stacking order of the `AbsoluteArrangement`. A higher ZIndex is drawn on top where
 components overlap; the same ZIndex keeps the order of the arrangement.

### Events  {#AbsoluteArrangement-Events}

{:.events}
None


### Methods  {#AbsoluteArrangement-Methods}

{:.methods}
None


## CardView  {#CardView}

A card: a vertical arrangement with rounded corners, a shadow and an optional border.
 CornerRadius, Elevation, BorderWidth and BorderColor come from AndroidViewComponent.
 Place any components inside it, one below another.



### Properties  {#CardView-Properties}

{:.properties}

{:id="CardView.AlignHorizontal" .number} *AlignHorizontal*
: A number that encodes how contents of the `CardView` are aligned horizontally. The choices
 are: `1` = left aligned, `2` = right aligned, `3` = horizontally centered. Alignment has no
 effect if the `CardView`'s [`Width`](#CardView.Width) is `Automatic`.

{:id="CardView.AlignVertical" .number} *AlignVertical*
: A number that encodes how the contents of the `CardView` are aligned vertically. The choices
 are: `1` = aligned at the top, `2` = vertically centered, `3` = aligned at the bottom.
 Alignment has no effect if the `CardView`'s [`Height`](#CardView.Height) is `Automatic`.

{:id="CardView.BackgroundColor" .color} *BackgroundColor*
: The color of the card.

{:id="CardView.BorderColor" .color} *BorderColor*
: The color of the border. A card starts with no border color.

{:id="CardView.BorderWidth" .number} *BorderWidth*
: Specifies the width of the `CardView`'s border, in pixels. 0 means no border.

{:id="CardView.CornerRadius" .number} *CornerRadius*
: How round the corners are, in pixels. A card starts at 16.

{:id="CardView.Elevation" .number} *Elevation*
: How high the card floats above the screen. A card starts at 4.

{:id="CardView.Height" .number .bo} *Height*
: Specifies the `CardView`'s vertical height, measured in pixels.

{:id="CardView.HeightPercent" .number .wo .bo} *HeightPercent*
: Specifies the `CardView`'s vertical height as a percentage
 of the [`Screen`'s `Height`](userinterface.html#Screen.Height).

{:id="CardView.Image" .text} *Image*
: Specifies the path of the background image of the `CardView`.

{:id="CardView.Left" .number} *Left*
: Specifies the position of the Left edge of the component relative to an
 AbsoluteArrangement.

{:id="CardView.Padding" .number} *Padding*
: The space between the edge of the card and its content, in pixels.

{:id="CardView.Top" .number} *Top*
: Specifies the position of the Top edge of the component relative to an
 AbsoluteArrangement.

{:id="CardView.Visible" .boolean} *Visible*
: Specifies whether the `CardView` should be visible on the screen.  Value is `true`{:.logic.block}
 if the `CardView` is showing and `false`{:.logic.block} if hidden.

{:id="CardView.Width" .number .bo} *Width*
: Specifies the horizontal width of the `CardView`, measured in pixels.

{:id="CardView.WidthPercent" .number .wo .bo} *WidthPercent*
: Specifies the horizontal width of the `CardView` as a percentage
 of the [`Screen`'s `Width`](userinterface.html#Screen.Width).

{:id="CardView.ZIndex" .number} *ZIndex*
: Specifies the stacking order of the `CardView`. A higher ZIndex is drawn on top where
 components overlap; the same ZIndex keeps the order of the arrangement.

### Events  {#CardView-Events}

{:.events}
None


### Methods  {#CardView-Methods}

{:.methods}
None


## DynamicComponents  {#DynamicComponents}

Creates any visible component while the app runs: buttons, labels, text boxes,
 arrangements, images, sliders, lists and the rest, or copies of a component
 made in the Designer. Each new component gets an id. Its properties come
 from a dictionary, and the "any component" blocks and events work with it.



### Properties  {#DynamicComponents-Properties}

{:.properties}

{:id="DynamicComponents.Count" .number .ro .bo} *Count*
: How many components exist.

{:id="DynamicComponents.Ids" .list .ro .bo} *Ids*
: The ids of all the components that exist, in the order they were made.

{:id="DynamicComponents.IncludeComponents" .text .do} *IncludeComponents*
: The component types added to the app for Create.

### Events  {#DynamicComponents-Events}

{:.events}

{:id="DynamicComponents.Created"} Created(*id*{:.text},*component*{:.any},*type*{:.text})
: A component was created by Create or Copy.

{:id="DynamicComponents.ErrorOccurred"} ErrorOccurred(*function*{:.text},*message*{:.text})
: Something went wrong, for example an unknown type or property.

{:id="DynamicComponents.Removed"} Removed(*id*{:.text})
: A component was removed.

### Methods  {#DynamicComponents-Methods}

{:.methods}

{:id="DynamicComponents.CallMethod" class="method returns any"} <i/> CallMethod(*component*{:.component},*method*{:.text},*arguments*{:.list})
: Calls a method of a component by its name, with a list of arguments, and returns its result.

{:id="DynamicComponents.Copy" class="method returns any"} <i/> Copy(*component*{:.component},*in*{:.component},*id*{:.text},*changes*{:.dictionary})
: Creates a copy of a component, with the same type and Designer properties, inside an arrangement or the Screen. Changes is a dictionary of properties to set on the copy (it can be empty). Copies of arrangements include their children. Returns the new component.

{:id="DynamicComponents.Create" class="method returns any"} <i/> Create(*in*{:.component},*type*{:.text},*id*{:.text},*properties*{:.dictionary})
: Creates a component of the given type (for example "Button", "Label" or "VerticalArrangement") inside an arrangement or the Screen. Give it an id, or leave the id empty to get one made for you. Properties is a dictionary of property names and values, such as Text, BackgroundColor, Width ("fill", "auto", "50%" or pixels) and FontSize. Returns the new component.

{:id="DynamicComponents.Exists" class="method returns boolean"} <i/> Exists(*id*{:.text})
: Tells whether a component with this id exists.

{:id="DynamicComponents.GetComponent" class="method returns any"} <i/> GetComponent(*id*{:.text})
: Returns the component with this id, or an empty text if there is none.

{:id="DynamicComponents.GetId" class="method returns text"} <i/> GetId(*component*{:.component})
: Returns the id of a component made by this DynamicComponents, or an empty text.

{:id="DynamicComponents.GetProperty" class="method returns any"} <i/> GetProperty(*component*{:.component},*name*{:.text})
: Returns the value of a property of a component by its name.

{:id="DynamicComponents.IdsIn" class="method returns list"} <i/> IdsIn(*in*{:.component})
: Returns the ids of the components made inside an arrangement (or the Screen), in order.

{:id="DynamicComponents.Move" class="method"} <i/> Move(*component*{:.component},*in*{:.component})
: Moves a component to another arrangement (or the Screen), at the end.

{:id="DynamicComponents.PropertiesOf" class="method returns dictionary"} <i/> PropertiesOf(*type*{:.text})
: Returns a dictionary with the Designer properties of a component type and their default values, ready to change and pass to Create.

{:id="DynamicComponents.Remove" class="method"} <i/> Remove(*id*{:.text})
: Removes the component with this id, and the components inside it.

{:id="DynamicComponents.RemoveAll" class="method"} <i/> RemoveAll()
: Removes every component made by this DynamicComponents.

{:id="DynamicComponents.RemoveComponent" class="method"} <i/> RemoveComponent(*component*{:.component})
: Removes a component made by this DynamicComponents.

{:id="DynamicComponents.SetProperties" class="method"} <i/> SetProperties(*component*{:.component},*properties*{:.dictionary})
: Sets the properties in the dictionary on a component.

{:id="DynamicComponents.SetProperty" class="method"} <i/> SetProperty(*component*{:.component},*name*{:.text},*value*{:.any})
: Sets one property of a component by its name.

{:id="DynamicComponents.TypeOf" class="method returns text"} <i/> TypeOf(*component*{:.component})
: Returns the type of a component, such as Button.

## HorizontalArrangement  {#HorizontalArrangement}

![HorizontalArrangement icon](images/horizontalarrangement.png)

 Use a horizontal arrangement component to display a group of components laid out from left to
 right.

 This component is a formatting element in which you place components that should be displayed
 from left to right. If you want to have components displayed one over another, use
 [`VerticalArrangement`](#VerticalArrangement) instead.

 In a `HorizontalArrangement`, components are arranged along the horizontal axis, vertically
 center-aligned.

 If a `HorizontalArrangement`'s [`Height`](#HorizontalArrangement.Height) property is set to `Automatic`, the actual
 height of the arrangement is determined by the tallest component in the arrangement whose
 [`Height`](#HorizontalArrangement.Height) property is not set to `Fill Parent`. If a `HorizontalArrangment`'s
 [`Height`](#HorizontalArrangement.Height) property is set to `Automatic` and it contains only components whose `Height`
 properties are set to `Fill Parent`, the actual height of the arrangement is calculated using
 the automatic heights of the components. If a `HorizontalArrangement`'s [`Height`](#HorizontalArrangement.Height)
 property is set to `Automatic` and it is empty, the [`Height`](#HorizontalArrangement.Height) will be 100.

 If a `HorizontalArrangement`'s [`Width`](#HorizontalArrangement.Width) property is set to `Automatic`, the actual width
 of the arrangement is determined by the sum of the widths of the components. **If a
 `HorizontalArrangement`'s [`Width`](#HorizontalArrangement.Width) property is set to `Automatic`, any components whose
 [`Width`](#HorizontalArrangement.Width) properties are set to `Fill Parent` will behave as if they were set to
 `Automatic`.**

 If a `HorizontalArrangement`'s [`Width`](#HorizontalArrangement.Width) properties are set to `Fill Parent` will equally
 take up the width not occupied by other components.



### Properties  {#HorizontalArrangement-Properties}

{:.properties}

{:id="HorizontalArrangement.AlignHorizontal" .number} *AlignHorizontal*
: A number that encodes how contents of the `HorizontalArrangement` are aligned horizontally. The choices
 are: `1` = left aligned, `2` = right aligned, `3` = horizontally centered. Alignment has no
 effect if the `HorizontalArrangement`'s [`Width`](#HorizontalArrangement.Width) is `Automatic`.

{:id="HorizontalArrangement.AlignVertical" .number} *AlignVertical*
: A number that encodes how the contents of the `HorizontalArrangement` are aligned vertically. The choices
 are: `1` = aligned at the top, `2` = vertically centered, `3` = aligned at the bottom.
 Alignment has no effect if the `HorizontalArrangement`'s [`Height`](#HorizontalArrangement.Height) is `Automatic`.

{:id="HorizontalArrangement.BackgroundColor" .color} *BackgroundColor*
: Specifies the background color of the HorizontalArrangement as an alpha-red-green-blue
 integer.  If an Image has been set, the color change will not be visible
 until the Image is removed.

{:id="HorizontalArrangement.BorderColor" .color} *BorderColor*
: Specifies the color of the `HorizontalArrangement`'s border.

{:id="HorizontalArrangement.BorderWidth" .number} *BorderWidth*
: Specifies the width of the `HorizontalArrangement`'s border, in pixels. 0 means no border.

{:id="HorizontalArrangement.CornerRadius" .number} *CornerRadius*
: Specifies the radius of the `HorizontalArrangement`'s corners, in pixels. 0 means square corners.

{:id="HorizontalArrangement.Elevation" .number} *Elevation*
: Specifies the shadow depth of the `HorizontalArrangement`, in pixels. 0 means no shadow.

{:id="HorizontalArrangement.Height" .number .bo} *Height*
: Specifies the `HorizontalArrangement`'s vertical height, measured in pixels.

{:id="HorizontalArrangement.HeightPercent" .number .wo .bo} *HeightPercent*
: Specifies the `HorizontalArrangement`'s vertical height as a percentage
 of the [`Screen`'s `Height`](userinterface.html#Screen.Height).

{:id="HorizontalArrangement.Image" .text} *Image*
: Specifies the path of the background image of the `HorizontalArrangement`.

{:id="HorizontalArrangement.Left" .number} *Left*
: Specifies the position of the Left edge of the component relative to an
 AbsoluteArrangement.

{:id="HorizontalArrangement.Top" .number} *Top*
: Specifies the position of the Top edge of the component relative to an
 AbsoluteArrangement.

{:id="HorizontalArrangement.Visible" .boolean} *Visible*
: Specifies whether the `HorizontalArrangement` should be visible on the screen.  Value is `true`{:.logic.block}
 if the `HorizontalArrangement` is showing and `false`{:.logic.block} if hidden.

{:id="HorizontalArrangement.Width" .number .bo} *Width*
: Specifies the horizontal width of the `HorizontalArrangement`, measured in pixels.

{:id="HorizontalArrangement.WidthPercent" .number .wo .bo} *WidthPercent*
: Specifies the horizontal width of the `HorizontalArrangement` as a percentage
 of the [`Screen`'s `Width`](userinterface.html#Screen.Width).

{:id="HorizontalArrangement.ZIndex" .number} *ZIndex*
: Specifies the stacking order of the `HorizontalArrangement`. A higher ZIndex is drawn on top where
 components overlap; the same ZIndex keeps the order of the arrangement.

### Events  {#HorizontalArrangement-Events}

{:.events}
None


### Methods  {#HorizontalArrangement-Methods}

{:.methods}
None


## HorizontalScrollArrangement  {#HorizontalScrollArrangement}

A formatting element in which to place components that should be displayed from left to right.
 If you wish to have components displayed one over another, use [`VerticalScrollArrangement`](#VerticalScrollArrangement)
 instead.

 This version is scrollable.



### Properties  {#HorizontalScrollArrangement-Properties}

{:.properties}

{:id="HorizontalScrollArrangement.AlignHorizontal" .number} *AlignHorizontal*
: A number that encodes how contents of the `HorizontalScrollArrangement` are aligned horizontally. The choices
 are: `1` = left aligned, `2` = right aligned, `3` = horizontally centered. Alignment has no
 effect if the `HorizontalScrollArrangement`'s [`Width`](#HorizontalScrollArrangement.Width) is `Automatic`.

{:id="HorizontalScrollArrangement.AlignVertical" .number} *AlignVertical*
: A number that encodes how the contents of the `HorizontalScrollArrangement` are aligned vertically. The choices
 are: `1` = aligned at the top, `2` = vertically centered, `3` = aligned at the bottom.
 Alignment has no effect if the `HorizontalScrollArrangement`'s [`Height`](#HorizontalScrollArrangement.Height) is `Automatic`.

{:id="HorizontalScrollArrangement.BackgroundColor" .color} *BackgroundColor*
: Specifies the background color of the HorizontalScrollArrangement as an alpha-red-green-blue
 integer.  If an Image has been set, the color change will not be visible
 until the Image is removed.

{:id="HorizontalScrollArrangement.BorderColor" .color} *BorderColor*
: Specifies the color of the `HorizontalScrollArrangement`'s border.

{:id="HorizontalScrollArrangement.BorderWidth" .number} *BorderWidth*
: Specifies the width of the `HorizontalScrollArrangement`'s border, in pixels. 0 means no border.

{:id="HorizontalScrollArrangement.CornerRadius" .number} *CornerRadius*
: Specifies the radius of the `HorizontalScrollArrangement`'s corners, in pixels. 0 means square corners.

{:id="HorizontalScrollArrangement.Elevation" .number} *Elevation*
: Specifies the shadow depth of the `HorizontalScrollArrangement`, in pixels. 0 means no shadow.

{:id="HorizontalScrollArrangement.Height" .number .bo} *Height*
: Specifies the `HorizontalScrollArrangement`'s vertical height, measured in pixels.

{:id="HorizontalScrollArrangement.HeightPercent" .number .wo .bo} *HeightPercent*
: Specifies the `HorizontalScrollArrangement`'s vertical height as a percentage
 of the [`Screen`'s `Height`](userinterface.html#Screen.Height).

{:id="HorizontalScrollArrangement.Image" .text} *Image*
: Specifies the path of the background image of the `HorizontalScrollArrangement`.

{:id="HorizontalScrollArrangement.Left" .number} *Left*
: Specifies the position of the Left edge of the component relative to an
 AbsoluteArrangement.

{:id="HorizontalScrollArrangement.Top" .number} *Top*
: Specifies the position of the Top edge of the component relative to an
 AbsoluteArrangement.

{:id="HorizontalScrollArrangement.Visible" .boolean} *Visible*
: Specifies whether the `HorizontalScrollArrangement` should be visible on the screen.  Value is `true`{:.logic.block}
 if the `HorizontalScrollArrangement` is showing and `false`{:.logic.block} if hidden.

{:id="HorizontalScrollArrangement.Width" .number .bo} *Width*
: Specifies the horizontal width of the `HorizontalScrollArrangement`, measured in pixels.

{:id="HorizontalScrollArrangement.WidthPercent" .number .wo .bo} *WidthPercent*
: Specifies the horizontal width of the `HorizontalScrollArrangement` as a percentage
 of the [`Screen`'s `Width`](userinterface.html#Screen.Width).

{:id="HorizontalScrollArrangement.ZIndex" .number} *ZIndex*
: Specifies the stacking order of the `HorizontalScrollArrangement`. A higher ZIndex is drawn on top where
 components overlap; the same ZIndex keeps the order of the arrangement.

### Events  {#HorizontalScrollArrangement-Events}

{:.events}
None


### Methods  {#HorizontalScrollArrangement-Methods}

{:.methods}
None


## TableArrangement  {#TableArrangement}

Use a table arrangement component to display a group of components in a tabular fashion.

 This component is a formatting element in which you place components that should be displayed
 in tabular form.

 In a `TableArrangement`, components are arranged in a grid of rows and columns, with not more
 than one component visible in each cell. **If multiple components occupy the same cell, only the
 last one will be visible.**

 Within each row, components are vertically center-aligned.

 The width of a column is determined by the widest component in that column. When calculating
 column width, the automatic width is used for components whose [`Width`](#TableArrangement.Width) property is set
 to `Fill Parent`. **However, each component will always fill the full width of the column that it
 occupies.**

 The height of a row is determined by the tallest component in that row whose [`Height`](#TableArrangement.Height)
 property is not set to `Fill Parent`. If a row contains only components whose [`Height`](#TableArrangement.Height)
 properties are set to `Fill Parent`, the height of the row is calculated using the automatic
 heights of the components.



### Properties  {#TableArrangement-Properties}

{:.properties}

{:id="TableArrangement.BorderColor" .color} *BorderColor*
: Specifies the color of the `TableArrangement`'s border.

{:id="TableArrangement.BorderWidth" .number} *BorderWidth*
: Specifies the width of the `TableArrangement`'s border, in pixels. 0 means no border.

{:id="TableArrangement.Columns" .number .do} *Columns*
: Determines the number of columns in the table.

{:id="TableArrangement.CornerRadius" .number} *CornerRadius*
: Specifies the radius of the `TableArrangement`'s corners, in pixels. 0 means square corners.

{:id="TableArrangement.Elevation" .number} *Elevation*
: Specifies the shadow depth of the `TableArrangement`, in pixels. 0 means no shadow.

{:id="TableArrangement.Height" .number .bo} *Height*
: Specifies the `TableArrangement`'s vertical height, measured in pixels.

{:id="TableArrangement.HeightPercent" .number .wo .bo} *HeightPercent*
: Specifies the `TableArrangement`'s vertical height as a percentage
 of the [`Screen`'s `Height`](userinterface.html#Screen.Height).

{:id="TableArrangement.Left" .number} *Left*
: Specifies the position of the Left edge of the component relative to an
 AbsoluteArrangement.

{:id="TableArrangement.Rows" .number .do} *Rows*
: Determines the number of rows in the table.

{:id="TableArrangement.Top" .number} *Top*
: Specifies the position of the Top edge of the component relative to an
 AbsoluteArrangement.

{:id="TableArrangement.Visible" .boolean} *Visible*
: Specifies whether the `TableArrangement` should be visible on the screen.  Value is `true`{:.logic.block}
 if the `TableArrangement` is showing and `false`{:.logic.block} if hidden.

{:id="TableArrangement.Width" .number .bo} *Width*
: Specifies the horizontal width of the `TableArrangement`, measured in pixels.

{:id="TableArrangement.WidthPercent" .number .wo .bo} *WidthPercent*
: Specifies the horizontal width of the `TableArrangement` as a percentage
 of the [`Screen`'s `Width`](userinterface.html#Screen.Width).

{:id="TableArrangement.ZIndex" .number} *ZIndex*
: Specifies the stacking order of the `TableArrangement`. A higher ZIndex is drawn on top where
 components overlap; the same ZIndex keeps the order of the arrangement.

### Events  {#TableArrangement-Events}

{:.events}
None


### Methods  {#TableArrangement-Methods}

{:.methods}
None


## VerticalArrangement  {#VerticalArrangement}

![VerticalArrangement icon](images/verticalarrangement.png)

 Use a `VerticalArrangement` component to display a group of components laid out from top to
 bottom, left-aligned.

 This component is a formatting element in which you place components that should be displayed
 one below another. The first child component is stored on top, the second beneath it, and so on.
 If you want to have components displayed next to one another, use [`HorizontalArrangement`](#HorizontalArrangement)
 instead.

 In a `VerticalArrangement`, components are arranged along the vertical axis, left-aligned.

 If a `VerticalArrangement`'s [`Width`](#VerticalArrangement.Width) property is set to `Automatic`, the actual width
 of the arrangement is determined by the widest component in the arrangement whose
 [`Width`](#VerticalArrangement.Width) property is not set to `Fill Parent`. If a `VerticalArrangement`'s
 [`Width`](#VerticalArrangement.Width) property is set to `Automatic` and it contains only components whose
 [`Width`](#VerticalArrangement.Width) properties are set to `Fill Parent`, the actual width of the arrangement is
 calculated using the automatic widths of the components. If a `VerticalArrangement`'s
 [`Width`](#VerticalArrangement.Width) property is set to `Automatic` and it is empty, the width will be 100.

 If a `VerticalArrangement`'s [`Height`](#VerticalArrangement.Height) property is set to `Automatic`, the actual height
 of the arrangement is determined by the sum of the heights of the components. **If a
 `VerticalArrangement`'s [`Height`](#VerticalArrangement.Height) property is set to `Automatic`, any components whose
 `Height` properties are set to `Fill Parent` will behave as if they were set to `Automatic`.**

 If a `VerticalArrangement`'s [`Height`](#VerticalArrangement.Height) property is set to `Fill Parent` or specified in
 pixels, any components whose Height properties are set to `Fill Parent` will equally take up the
 height not occupied by other components.



### Properties  {#VerticalArrangement-Properties}

{:.properties}

{:id="VerticalArrangement.AlignHorizontal" .number} *AlignHorizontal*
: A number that encodes how contents of the `VerticalArrangement` are aligned horizontally. The choices
 are: `1` = left aligned, `2` = right aligned, `3` = horizontally centered. Alignment has no
 effect if the `VerticalArrangement`'s [`Width`](#VerticalArrangement.Width) is `Automatic`.

{:id="VerticalArrangement.AlignVertical" .number} *AlignVertical*
: A number that encodes how the contents of the `VerticalArrangement` are aligned vertically. The choices
 are: `1` = aligned at the top, `2` = vertically centered, `3` = aligned at the bottom.
 Alignment has no effect if the `VerticalArrangement`'s [`Height`](#VerticalArrangement.Height) is `Automatic`.

{:id="VerticalArrangement.BackgroundColor" .color} *BackgroundColor*
: Specifies the background color of the VerticalArrangement as an alpha-red-green-blue
 integer.  If an Image has been set, the color change will not be visible
 until the Image is removed.

{:id="VerticalArrangement.BorderColor" .color} *BorderColor*
: Specifies the color of the `VerticalArrangement`'s border.

{:id="VerticalArrangement.BorderWidth" .number} *BorderWidth*
: Specifies the width of the `VerticalArrangement`'s border, in pixels. 0 means no border.

{:id="VerticalArrangement.CornerRadius" .number} *CornerRadius*
: Specifies the radius of the `VerticalArrangement`'s corners, in pixels. 0 means square corners.

{:id="VerticalArrangement.Elevation" .number} *Elevation*
: Specifies the shadow depth of the `VerticalArrangement`, in pixels. 0 means no shadow.

{:id="VerticalArrangement.Height" .number .bo} *Height*
: Specifies the `VerticalArrangement`'s vertical height, measured in pixels.

{:id="VerticalArrangement.HeightPercent" .number .wo .bo} *HeightPercent*
: Specifies the `VerticalArrangement`'s vertical height as a percentage
 of the [`Screen`'s `Height`](userinterface.html#Screen.Height).

{:id="VerticalArrangement.Image" .text} *Image*
: Specifies the path of the background image of the `VerticalArrangement`.

{:id="VerticalArrangement.Left" .number} *Left*
: Specifies the position of the Left edge of the component relative to an
 AbsoluteArrangement.

{:id="VerticalArrangement.Top" .number} *Top*
: Specifies the position of the Top edge of the component relative to an
 AbsoluteArrangement.

{:id="VerticalArrangement.Visible" .boolean} *Visible*
: Specifies whether the `VerticalArrangement` should be visible on the screen.  Value is `true`{:.logic.block}
 if the `VerticalArrangement` is showing and `false`{:.logic.block} if hidden.

{:id="VerticalArrangement.Width" .number .bo} *Width*
: Specifies the horizontal width of the `VerticalArrangement`, measured in pixels.

{:id="VerticalArrangement.WidthPercent" .number .wo .bo} *WidthPercent*
: Specifies the horizontal width of the `VerticalArrangement` as a percentage
 of the [`Screen`'s `Width`](userinterface.html#Screen.Width).

{:id="VerticalArrangement.ZIndex" .number} *ZIndex*
: Specifies the stacking order of the `VerticalArrangement`. A higher ZIndex is drawn on top where
 components overlap; the same ZIndex keeps the order of the arrangement.

### Events  {#VerticalArrangement-Events}

{:.events}
None


### Methods  {#VerticalArrangement-Methods}

{:.methods}
None


## VerticalScrollArrangement  {#VerticalScrollArrangement}

A formatting element in which to place components that should be displayed one below another.
 (The first child component is stored on top, the second beneath it, etc.) If you wish to have
 components displayed next to one another, use [`HorizontalScrollArrangement`](#HorizontalScrollArrangement) instead.

 This version is scrollable.



### Properties  {#VerticalScrollArrangement-Properties}

{:.properties}

{:id="VerticalScrollArrangement.AlignHorizontal" .number} *AlignHorizontal*
: A number that encodes how contents of the `VerticalScrollArrangement` are aligned horizontally. The choices
 are: `1` = left aligned, `2` = right aligned, `3` = horizontally centered. Alignment has no
 effect if the `VerticalScrollArrangement`'s [`Width`](#VerticalScrollArrangement.Width) is `Automatic`.

{:id="VerticalScrollArrangement.AlignVertical" .number} *AlignVertical*
: A number that encodes how the contents of the `VerticalScrollArrangement` are aligned vertically. The choices
 are: `1` = aligned at the top, `2` = vertically centered, `3` = aligned at the bottom.
 Alignment has no effect if the `VerticalScrollArrangement`'s [`Height`](#VerticalScrollArrangement.Height) is `Automatic`.

{:id="VerticalScrollArrangement.BackgroundColor" .color} *BackgroundColor*
: Specifies the background color of the VerticalScrollArrangement as an alpha-red-green-blue
 integer.  If an Image has been set, the color change will not be visible
 until the Image is removed.

{:id="VerticalScrollArrangement.BorderColor" .color} *BorderColor*
: Specifies the color of the `VerticalScrollArrangement`'s border.

{:id="VerticalScrollArrangement.BorderWidth" .number} *BorderWidth*
: Specifies the width of the `VerticalScrollArrangement`'s border, in pixels. 0 means no border.

{:id="VerticalScrollArrangement.CornerRadius" .number} *CornerRadius*
: Specifies the radius of the `VerticalScrollArrangement`'s corners, in pixels. 0 means square corners.

{:id="VerticalScrollArrangement.Elevation" .number} *Elevation*
: Specifies the shadow depth of the `VerticalScrollArrangement`, in pixels. 0 means no shadow.

{:id="VerticalScrollArrangement.Height" .number .bo} *Height*
: Specifies the `VerticalScrollArrangement`'s vertical height, measured in pixels.

{:id="VerticalScrollArrangement.HeightPercent" .number .wo .bo} *HeightPercent*
: Specifies the `VerticalScrollArrangement`'s vertical height as a percentage
 of the [`Screen`'s `Height`](userinterface.html#Screen.Height).

{:id="VerticalScrollArrangement.Image" .text} *Image*
: Specifies the path of the background image of the `VerticalScrollArrangement`.

{:id="VerticalScrollArrangement.Left" .number} *Left*
: Specifies the position of the Left edge of the component relative to an
 AbsoluteArrangement.

{:id="VerticalScrollArrangement.Top" .number} *Top*
: Specifies the position of the Top edge of the component relative to an
 AbsoluteArrangement.

{:id="VerticalScrollArrangement.Visible" .boolean} *Visible*
: Specifies whether the `VerticalScrollArrangement` should be visible on the screen.  Value is `true`{:.logic.block}
 if the `VerticalScrollArrangement` is showing and `false`{:.logic.block} if hidden.

{:id="VerticalScrollArrangement.Width" .number .bo} *Width*
: Specifies the horizontal width of the `VerticalScrollArrangement`, measured in pixels.

{:id="VerticalScrollArrangement.WidthPercent" .number .wo .bo} *WidthPercent*
: Specifies the horizontal width of the `VerticalScrollArrangement` as a percentage
 of the [`Screen`'s `Width`](userinterface.html#Screen.Width).

{:id="VerticalScrollArrangement.ZIndex" .number} *ZIndex*
: Specifies the stacking order of the `VerticalScrollArrangement`. A higher ZIndex is drawn on top where
 components overlap; the same ZIndex keeps the order of the arrangement.

### Events  {#VerticalScrollArrangement-Events}

{:.events}
None


### Methods  {#VerticalScrollArrangement-Methods}

{:.methods}
None

