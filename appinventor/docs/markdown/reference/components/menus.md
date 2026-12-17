---
layout: documentation
title: Menus
---

[&laquo; Back to index](index.html)
# Menus

Table of Contents:

* [BottomSheetMenu](#BottomSheetMenu)
* [DropdownMenu](#DropdownMenu)
* [MenuBar](#MenuBar)
* [OptionsMenu](#OptionsMenu)
* [PopupMenu](#PopupMenu)
* [SideMenu](#SideMenu)

## BottomSheetMenu  {#BottomSheetMenu}

A menu that slides up from the bottom of the screen.



### Properties  {#BottomSheetMenu-Properties}

{:.properties}

{:id="BottomSheetMenu.BackgroundColor" .color} *BackgroundColor*
: The color of the sheet. Used on Android; iOS draws its own action sheet.

{:id="BottomSheetMenu.CancelText" .text} *CancelText*
: The text of the last row, which closes the menu. Leave it empty for no such row.

{:id="BottomSheetMenu.FontSize" .number} *FontSize*
: The size of the texts.

{:id="BottomSheetMenu.Items" .list .bo} *Items*
: The items of the menu, as a list of texts.

{:id="BottomSheetMenu.ItemsFromString" .text .wo} *ItemsFromString*
: The items, separated by commas.

{:id="BottomSheetMenu.TextColor" .color} *TextColor*
: The color of the texts. Used on Android; iOS draws its own action sheet.

{:id="BottomSheetMenu.Title" .text} *Title*
: A title shown above the items. Leave it empty for no title.

### Events  {#BottomSheetMenu-Events}

{:.events}

{:id="BottomSheetMenu.Canceled"} Canceled()
: The menu closed without a choice.

{:id="BottomSheetMenu.ItemSelected"} ItemSelected(*index*{:.number},*item*{:.text})
: An item was chosen. The index starts at 1.

### Methods  {#BottomSheetMenu-Methods}

{:.methods}

{:id="BottomSheetMenu.AddItem" class="method"} <i/> AddItem(*item*{:.text})
: Adds an item at the end of the menu.

{:id="BottomSheetMenu.Clear" class="method"} <i/> Clear()
: Removes all items.

{:id="BottomSheetMenu.Hide" class="method"} <i/> Hide()
: Closes the menu, if it is open, without a choice.

{:id="BottomSheetMenu.RemoveItem" class="method"} <i/> RemoveItem(*item*{:.text})
: Removes the item with this text.

{:id="BottomSheetMenu.Show" class="method"} <i/> Show()
: Opens the menu.

## DropdownMenu  {#DropdownMenu}

A button in the layout that opens a list of choices under it.



### Properties  {#DropdownMenu-Properties}

{:.properties}

{:id="DropdownMenu.BackgroundColor" .color} *BackgroundColor*
: Property for BackgroundColor

{:id="DropdownMenu.BorderColor" .color} *BorderColor*
: Specifies the color of the `DropdownMenu`'s border.

{:id="DropdownMenu.BorderWidth" .number} *BorderWidth*
: Specifies the width of the `DropdownMenu`'s border, in pixels. 0 means no border.

{:id="DropdownMenu.CornerRadius" .number} *CornerRadius*
: Specifies the radius of the `DropdownMenu`'s corners, in pixels. 0 means square corners.

{:id="DropdownMenu.Elevation" .number} *Elevation*
: Specifies the shadow depth of the `DropdownMenu`, in pixels. 0 means no shadow.

{:id="DropdownMenu.Enabled" .boolean} *Enabled*
: Property for Enabled

{:id="DropdownMenu.FontSize" .number} *FontSize*
: Property for FontSize

{:id="DropdownMenu.Height" .number .bo} *Height*
: Specifies the `DropdownMenu`'s vertical height, measured in pixels.

{:id="DropdownMenu.HeightPercent" .number .wo .bo} *HeightPercent*
: Specifies the `DropdownMenu`'s vertical height as a percentage
 of the [`Screen`'s `Height`](userinterface.html#Screen.Height).

{:id="DropdownMenu.Items" .list .bo} *Items*
: The choices as a list.

{:id="DropdownMenu.ItemsFromString" .text .wo} *ItemsFromString*
: The choices, separated by commas.

{:id="DropdownMenu.Left" .number} *Left*
: Specifies the position of the Left edge of the component relative to an
 AbsoluteArrangement.

{:id="DropdownMenu.Selection" .text .ro .bo} *Selection*
: The chosen item.

{:id="DropdownMenu.SelectionIndex" .number .bo} *SelectionIndex*
: The chosen item, counting from 1. 0 means none.

{:id="DropdownMenu.ShowSelection" .boolean} *ShowSelection*
: Shows the chosen item on the button.

{:id="DropdownMenu.Text" .text} *Text*
: The text on the button before a choice is made.

{:id="DropdownMenu.TextColor" .color} *TextColor*
: Property for TextColor

{:id="DropdownMenu.Top" .number} *Top*
: Specifies the position of the Top edge of the component relative to an
 AbsoluteArrangement.

{:id="DropdownMenu.Visible" .boolean} *Visible*
: Specifies whether the `DropdownMenu` should be visible on the screen.  Value is `true`{:.logic.block}
 if the `DropdownMenu` is showing and `false`{:.logic.block} if hidden.

{:id="DropdownMenu.Width" .number .bo} *Width*
: Specifies the horizontal width of the `DropdownMenu`, measured in pixels.

{:id="DropdownMenu.WidthPercent" .number .wo .bo} *WidthPercent*
: Specifies the horizontal width of the `DropdownMenu` as a percentage
 of the [`Screen`'s `Width`](userinterface.html#Screen.Width).

{:id="DropdownMenu.ZIndex" .number} *ZIndex*
: Specifies the stacking order of the `DropdownMenu`. A higher ZIndex is drawn on top where
 components overlap; the same ZIndex keeps the order of the arrangement.

### Events  {#DropdownMenu-Events}

{:.events}

{:id="DropdownMenu.ItemSelected"} ItemSelected(*index*{:.number},*item*{:.text})
: A choice was made. The index counts from 1.

### Methods  {#DropdownMenu-Methods}

{:.methods}

{:id="DropdownMenu.AddItem" class="method"} <i/> AddItem(*item*{:.text})
: Adds a choice at the end.

{:id="DropdownMenu.Clear" class="method"} <i/> Clear()
: Removes every choice.

{:id="DropdownMenu.Open" class="method"} <i/> Open()
: Opens the list of choices.

{:id="DropdownMenu.RemoveItem" class="method"} <i/> RemoveItem(*item*{:.text})
: Removes the first choice with this text.

## MenuBar  {#MenuBar}

A menu that sits in the screen layout: a toolbar, tabs, a bottom navigation
 bar or a row of chips.



### Properties  {#MenuBar-Properties}

{:.properties}

{:id="MenuBar.BackgroundColor" .color} *BackgroundColor*
: Property for BackgroundColor

{:id="MenuBar.BorderColor" .color} *BorderColor*
: Specifies the color of the `MenuBar`'s border.

{:id="MenuBar.BorderWidth" .number} *BorderWidth*
: Specifies the width of the `MenuBar`'s border, in pixels. 0 means no border.

{:id="MenuBar.CornerRadius" .number} *CornerRadius*
: Specifies the radius of the `MenuBar`'s corners, in pixels. 0 means square corners.

{:id="MenuBar.Elevation" .number} *Elevation*
: Specifies the shadow depth of the `MenuBar`, in pixels. 0 means no shadow.

{:id="MenuBar.FontSize" .number} *FontSize*
: Property for FontSize

{:id="MenuBar.Height" .number .bo} *Height*
: Specifies the `MenuBar`'s vertical height, measured in pixels.

{:id="MenuBar.HeightPercent" .number .wo .bo} *HeightPercent*
: Specifies the `MenuBar`'s vertical height as a percentage
 of the [`Screen`'s `Height`](userinterface.html#Screen.Height).

{:id="MenuBar.Images" .text} *Images*
: Optional picture file names, separated by commas, one for each item in the same order. The pictures take the item color.

{:id="MenuBar.Items" .list .bo} *Items*
: The items as a list.

{:id="MenuBar.ItemsFromString" .text .wo} *ItemsFromString*
: The items, separated by commas.

{:id="MenuBar.Left" .number} *Left*
: Specifies the position of the Left edge of the component relative to an
 AbsoluteArrangement.

{:id="MenuBar.SelectedColor" .color} *SelectedColor*
: The color of the chosen item.

{:id="MenuBar.Selection" .text .ro .bo} *Selection*
: The chosen item.

{:id="MenuBar.SelectionIndex" .number} *SelectionIndex*
: The chosen item, counting from 1. 0 means none.

{:id="MenuBar.Style" .text} *Style*
: How the menu looks: Toolbar, Tabs, BottomNavigation or Chips.

{:id="MenuBar.TextColor" .color} *TextColor*
: Property for TextColor

{:id="MenuBar.Top" .number} *Top*
: Specifies the position of the Top edge of the component relative to an
 AbsoluteArrangement.

{:id="MenuBar.Visible" .boolean} *Visible*
: Specifies whether the `MenuBar` should be visible on the screen.  Value is `true`{:.logic.block}
 if the `MenuBar` is showing and `false`{:.logic.block} if hidden.

{:id="MenuBar.Width" .number .bo} *Width*
: Specifies the horizontal width of the `MenuBar`, measured in pixels.

{:id="MenuBar.WidthPercent" .number .wo .bo} *WidthPercent*
: Specifies the horizontal width of the `MenuBar` as a percentage
 of the [`Screen`'s `Width`](userinterface.html#Screen.Width).

{:id="MenuBar.ZIndex" .number} *ZIndex*
: Specifies the stacking order of the `MenuBar`. A higher ZIndex is drawn on top where
 components overlap; the same ZIndex keeps the order of the arrangement.

### Events  {#MenuBar-Events}

{:.events}

{:id="MenuBar.ItemSelected"} ItemSelected(*index*{:.number},*item*{:.text})
: An item was tapped. The index counts from 1.

### Methods  {#MenuBar-Methods}

{:.methods}

{:id="MenuBar.AddItem" class="method"} <i/> AddItem(*item*{:.text})
: Adds an item at the end.

{:id="MenuBar.Clear" class="method"} <i/> Clear()
: Removes every item.

{:id="MenuBar.RemoveItem" class="method"} <i/> RemoveItem(*item*{:.text})
: Removes the first item with this text.

## OptionsMenu  {#OptionsMenu}

Adds items to the menu of the screen's title bar.



### Properties  {#OptionsMenu-Properties}

{:.properties}

{:id="OptionsMenu.ActionCount" .number} *ActionCount*
: How many of the first items also show as buttons in the title bar, when there is room.

{:id="OptionsMenu.Items" .list .bo} *Items*
: The items of the menu, as a list of texts.

{:id="OptionsMenu.ItemsFromString" .text .wo} *ItemsFromString*
: The items, separated by commas, for example: Share, Settings, Help.

{:id="OptionsMenu.Visible" .boolean} *Visible*
: Whether the items show in the menu.

### Events  {#OptionsMenu-Events}

{:.events}

{:id="OptionsMenu.ItemSelected"} ItemSelected(*index*{:.number},*item*{:.text})
: An item was chosen. The index starts at 1.

### Methods  {#OptionsMenu-Methods}

{:.methods}

{:id="OptionsMenu.AddItem" class="method"} <i/> AddItem(*item*{:.text})
: Adds an item at the end of the menu.

{:id="OptionsMenu.Clear" class="method"} <i/> Clear()
: Removes all items.

{:id="OptionsMenu.RemoveItem" class="method"} <i/> RemoveItem(*item*{:.text})
: Removes the item with this text.

## PopupMenu  {#PopupMenu}

A small menu that opens next to a component.



### Properties  {#PopupMenu-Properties}

{:.properties}

{:id="PopupMenu.Items" .list .bo} *Items*
: The items of the menu, as a list of texts.

{:id="PopupMenu.ItemsFromString" .text .wo} *ItemsFromString*
: The items, separated by commas, for example: Edit, Copy, Delete.

{:id="PopupMenu.Title" .text} *Title*
: A title shown above the items. Leave it empty for no title.

### Events  {#PopupMenu-Events}

{:.events}

{:id="PopupMenu.Dismissed"} Dismissed()
: The menu closed without a choice.

{:id="PopupMenu.ItemSelected"} ItemSelected(*index*{:.number},*item*{:.text})
: An item was chosen. The index starts at 1.

### Methods  {#PopupMenu-Methods}

{:.methods}

{:id="PopupMenu.AddItem" class="method"} <i/> AddItem(*item*{:.text})
: Adds an item at the end of the menu.

{:id="PopupMenu.Clear" class="method"} <i/> Clear()
: Removes all items.

{:id="PopupMenu.RemoveItem" class="method"} <i/> RemoveItem(*item*{:.text})
: Removes the item with this text.

{:id="PopupMenu.Show" class="method"} <i/> Show(*component*{:.component})
: Opens the menu next to the component.

## SideMenu  {#SideMenu}

A side menu (drawer) that slides in from the left or the right of the screen.



### Properties  {#SideMenu-Properties}

{:.properties}

{:id="SideMenu.BackgroundColor" .color} *BackgroundColor*
: The color of the menu.

{:id="SideMenu.FontSize" .number} *FontSize*
: The size of the items' texts.

{:id="SideMenu.FromRight" .boolean} *FromRight*
: Whether the menu comes from the right edge instead of the left.

{:id="SideMenu.HeaderColor" .color} *HeaderColor*
: The color of the header.

{:id="SideMenu.HeaderTextColor" .color} *HeaderTextColor*
: The color of the header's text.

{:id="SideMenu.IsOpen" .boolean .ro .bo} *IsOpen*
: Whether the menu is open.

{:id="SideMenu.Items" .list .bo} *Items*
: The items of the menu, as a list of texts.

{:id="SideMenu.ItemsFromString" .text .wo} *ItemsFromString*
: The items, separated by commas.

{:id="SideMenu.TextColor" .color} *TextColor*
: The color of the items' texts.

{:id="SideMenu.Title" .text} *Title*
: The text in the header at the top of the menu. Leave it empty for no header.

{:id="SideMenu.WidthPercent" .number} *WidthPercent*
: The width of the menu, as a percent of the screen width (20 to 100).

### Events  {#SideMenu-Events}

{:.events}

{:id="SideMenu.Closed"} Closed()
: The menu closed.

{:id="SideMenu.ItemSelected"} ItemSelected(*index*{:.number},*item*{:.text})
: An item was chosen. The index starts at 1. The menu closes first.

{:id="SideMenu.Opened"} Opened()
: The menu opened.

### Methods  {#SideMenu-Methods}

{:.methods}

{:id="SideMenu.AddItem" class="method"} <i/> AddItem(*item*{:.text})
: Adds an item at the end of the menu.

{:id="SideMenu.Clear" class="method"} <i/> Clear()
: Removes all items.

{:id="SideMenu.Close" class="method"} <i/> Close()
: Slides the menu out.

{:id="SideMenu.Open" class="method"} <i/> Open()
: Slides the menu in.

{:id="SideMenu.RemoveItem" class="method"} <i/> RemoveItem(*item*{:.text})
: Removes the item with this text.

{:id="SideMenu.Toggle" class="method"} <i/> Toggle()
: Opens the menu if it is closed, and closes it if it is open.
