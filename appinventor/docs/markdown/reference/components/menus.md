---
layout: documentation
title: Menus
---

[&laquo; Back to index](index.html)
# Menus

Table of Contents:

* [BottomSheetMenu](#BottomSheetMenu)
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
