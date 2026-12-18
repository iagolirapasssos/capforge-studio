---
layout: documentation
title: Drawing and Animation
---

[&laquo; Back to index](index.html)
# Drawing and Animation

Table of Contents:

* [Ball](#Ball)
* [Canvas](#Canvas)
* [ImageSprite](#ImageSprite)
* [ParallaxLayer](#ParallaxLayer)
* [PhysicsWorld](#PhysicsWorld)
* [TileMap](#TileMap)

## Ball  {#Ball}

A round 'sprite' that can be placed on a [`Canvas`](#Canvas), where it can react to touches and drags,
 interact with other sprites ([`ImageSprite`](#ImageSprite)s and other `Ball`s) and the edge of the
 `Canvas`, and move according to its property values.

 For example, to have a `Ball` move 4 pixels toward the top of a `Canvas` every 500 milliseconds
 (half second), you would set the [`Speed`](#Ball.Speed) property to 4 [pixels], the
 [`Interval`](#Ball.Interval) property to 500 [milliseconds], the [`Heading`](#Ball.Heading) property to
 90 [degrees], and the [`Enabled`](#Ball.Enabled) property to `true`{:.logic.block}. These and its
 other properties can be changed at any time.

 The difference between a `Ball` and an `ImageSprite` is that the latter can get its appearance
 from an image file, while a `Ball`'s appearance can only be changed by varying its
 [`PaintColor`](#Ball.PaintColor) and [`Radius`](#Ball.Radius) properties.



### Properties  {#Ball-Properties}

{:.properties}

{:id="Ball.Enabled" .boolean} *Enabled*
: Controls whether the `Ball` moves when its speed is non-zero.

{:id="Ball.Heading" .number} *Heading*
: The `Ball`'s heading in degrees above the positive x-axis. Zero degrees is toward the right
 of the screen; 90 degrees is toward the top of the screen.

{:id="Ball.Interval" .number} *Interval*
: The interval in milliseconds at which the `Ball`'s position is updated. For example, if the
 `Interval` is 50 and the [`Speed`](#Ball.Speed) is 10, then the `Ball` will move 10 pixels
 every 50 milliseconds.

{:id="Ball.OriginAtCenter" .boolean .wo .do} *OriginAtCenter*
: Whether the x- and y-coordinates should represent the center of the `Ball`
 (`true`{:.logic.block}) or its left and top edges (`false`{:.logic.block}).

{:id="Ball.PaintColor" .color} *PaintColor*
: The color of the `Ball`.

{:id="Ball.Radius" .number} *Radius*
: The distance from the center of the `Ball` to its edge.

{:id="Ball.Speed" .number} *Speed*
: The speed at which the `Ball` moves. The `Ball` moves this many pixels every
 [`Interval`](#Ball.Interval) milliseconds if [`Enabled`](#Ball.Enabled) is `true`{:.logic.block}.

{:id="Ball.Visible" .boolean} *Visible*
: Sets whether sprite should be visible.

{:id="Ball.X" .number} *X*
: The horizontal coordinate of the `Ball`, increasing as the `Ball` moves right. If the property
 [`OriginAtCenter`](#Ball.OriginAtCenter) is true, the coordinate is for the center of the `Ball`;
 otherwise, it is for the leftmost point of the `Ball`.

{:id="Ball.Y" .number} *Y*
: The vertical coordinate of the `Ball`, increasing as the `Ball` moves down. If the property
 [`OriginAtCenter`](#Ball.OriginAtCenter) is true, the coordinate is for the center of the `Ball`
 otherwise, it is for the uppermost point of the `Ball`.

{:id="Ball.Z" .number} *Z*
: How the Ball should be layered relative to other Balls and ImageSprites, with higher-numbered layers in front of lower-numbered layers.

### Events  {#Ball-Events}

{:.events}

{:id="Ball.CollidedWith"} CollidedWith(*other*{:.component})
: Event handler called when two enabled sprites ([`Ball`](#Ball)s or [`ImageSprite`](#ImageSprite)s)
 collide. Note that checking for collisions with a rotated `ImageSprite` currently
 checks against its unrotated position. Therefore, collision
 checking will be inaccurate for tall narrow or short wide sprites that are
 rotated.

{:id="Ball.Dragged"} Dragged(*startX*{:.number},*startY*{:.number},*prevX*{:.number},*prevY*{:.number},*currentX*{:.number},*currentY*{:.number})
: Event handler for Dragged events.  On all calls, the starting coordinates
 are where the screen was first touched, and the "current" coordinates
 describe the endpoint of the current line segment.  On the first call
 within a given drag, the "previous" coordinates are the same as the
 starting coordinates; subsequently, they are the "current" coordinates
 from the prior call. Note that the `Ball` won't actually move
 anywhere in response to the Dragged event unless
 [`MoveTo`](#Ball.MoveTo) is specifically called.

{:id="Ball.EdgeReached"} EdgeReached(*edge*{:.number})
: Event handler called when the `Ball` reaches an `edge`{:.variable.block} of the screen.
 If [`Bounce`](#Ball.Bounce) is then called with that edge, the sprite will appear to bounce off
 of the edge it reached. Edge here is represented as an integer that indicates one of eight
 directions north(1), northeast(2), east(3), southeast(4), south (-1), southwest(-2), west(-3),
 and northwest(-4).

{:id="Ball.Flung"} Flung(*x*{:.number},*y*{:.number},*speed*{:.number},*heading*{:.number},*xvel*{:.number},*yvel*{:.number})
: When a fling gesture (quick swipe) is made on the sprite: provides
 the (x,y) position of the start of the fling, relative to the upper
 left of the canvas. Also provides the speed (pixels per millisecond) and heading
 (-180 to 180 degrees) of the fling, as well as the x velocity and y velocity
 components of the fling's vector.

{:id="Ball.NoLongerCollidingWith"} NoLongerCollidingWith(*other*{:.component})
: Event indicating that a pair of sprites are no longer colliding.

{:id="Ball.TouchDown"} TouchDown(*x*{:.number},*y*{:.number})
: When the user begins touching the sprite (places finger on sprite and
 leaves it there): provides the (x,y) position of the touch, relative
 to the upper left of the canvas

{:id="Ball.TouchUp"} TouchUp(*x*{:.number},*y*{:.number})
: When the user stops touching the sprite (lifts finger after a
 TouchDown event): provides the (x,y) position of the touch, relative
 to the upper left of the canvas.

{:id="Ball.Touched"} Touched(*x*{:.number},*y*{:.number})
: When the user touches the sprite and then immediately lifts finger: provides
 the (x,y) position of the touch, relative to the upper left of the canvas.

### Methods  {#Ball-Methods}

{:.methods}

{:id="Ball.Bounce" class="method"} <i/> Bounce(*edge*{:.number})
: Makes this `Ball` bounce, as if off a wall. For normal bouncing, the `edge` argument should
 be the one returned by [`EdgeReached`](#Ball.EdgeReached).

{:id="Ball.CollidingWith" class="method returns boolean"} <i/> CollidingWith(*other*{:.component})
: Indicates whether a collision has been registered between this `Ball`
 and the passed `other` sprite.

{:id="Ball.MoveIntoBounds" class="method"} <i/> MoveIntoBounds()
: Moves the sprite back in bounds if part of it extends out of bounds,
 having no effect otherwise. If the sprite is too wide to fit on the
 canvas, this aligns the left side of the sprite with the left side of the
 canvas. If the sprite is too tall to fit on the canvas, this aligns the
 top side of the sprite with the top side of the canvas.

{:id="Ball.MoveTo" class="method"} <i/> MoveTo(*x*{:.number},*y*{:.number})
: Sets the `x` and `y` coordinates of the `Ball`. If [`OriginAtCenter`](#Ball.OriginAtCenter) is true,
 the center of the `Ball` will be placed here. Otherwise, the top left edge of the `Ball` will
 be placed at the specified coordinates.

{:id="Ball.MoveToPoint" class="method"} <i/> MoveToPoint(*coordinates*{:.list})
: Moves the Ball so that its origin is at the specified x and y coordinates.

{:id="Ball.PointInDirection" class="method"} <i/> PointInDirection(*x*{:.number},*y*{:.number})
: Turns this `Ball` to point toward the point with the coordinates `(x, y)`.

{:id="Ball.PointTowards" class="method"} <i/> PointTowards(*target*{:.component})
: Turns this `Ball` to point towards a given `target` sprite. The new heading will be parallel
 to the line joining the origins of the two sprites.

## Canvas  {#Canvas}

A two-dimensional touch-sensitive rectangular panel on which drawing can
 be done and sprites can be moved.

 The [`BackgroundColor`](#Canvas.BackgroundColor), [`PaintColor`](#Canvas.PaintColor), [`BackgroundImage`](#Canvas.BackgroundImage),
 [`Width`](#Canvas.Width), and [`Height`](#Canvas.Height) of the `Canvas` can be set in either the Designer or in
 the Blocks Editor. The `Width` and `Height` are measured in pixels and must be positive.

 Any location on the `Canvas` can be specified as a pair of `(X, Y)` values, where

 * X is the number of pixels away from the left edge of the `Canvas`
 * Y is the number of pixels away from the top edge of the `Canvas`

 There are events to tell when and where a `Canvas` has been touched or a Sprite
 ([`ImageSprite`](#ImageSprite) or [`Ball`](#Ball)) has been dragged. There are also methods for drawing
 points, lines, circles, shapes, arcs, and text.



### Properties  {#Canvas-Properties}

{:.properties}

{:id="Canvas.ActiveLayer" .text .bo} *ActiveLayer*
: The layer that drawing methods draw on.

{:id="Canvas.BackgroundColor" .color} *BackgroundColor*
: Specifies the Canvas's background color as an alpha-red-green-blue
 integer, i.e., `0xAARRGGBB`.  An alpha of `00`
 indicates fully transparent and `FF` means opaque.
 The background color only shows if there is no background image.

{:id="Canvas.BackgroundImage" .text} *BackgroundImage*
: Specifies the name of a file containing the background image for the `Canvas`.

{:id="Canvas.BackgroundImageinBase64" .text .wo .bo} *BackgroundImageinBase64*
: Set the background image in Base64 format. This requires API level >= 8. For devices with API level less than 8, setting this will end up with an empty background.

{:id="Canvas.BorderColor" .color} *BorderColor*
: Specifies the color of the `Canvas`'s border.

{:id="Canvas.BorderWidth" .number} *BorderWidth*
: Specifies the width of the `Canvas`'s border, in pixels. 0 means no border.

{:id="Canvas.CameraX" .number .bo} *CameraX*
: The x position in the world of the left edge of the screen. Change it to scroll the world.

{:id="Canvas.CameraY" .number .bo} *CameraY*
: The y position in the world of the top edge of the screen. Change it to scroll the world.

{:id="Canvas.CanRedo" .boolean .ro .bo} *CanRedo*
: True when there is a step that Redo can bring back.

{:id="Canvas.CanUndo" .boolean .ro .bo} *CanUndo*
: True when there is a drawing step that Undo can take back.

{:id="Canvas.CornerRadius" .number} *CornerRadius*
: Specifies the radius of the `Canvas`'s corners, in pixels. 0 means square corners.

{:id="Canvas.Elevation" .number} *Elevation*
: Specifies the shadow depth of the `Canvas`, in pixels. 0 means no shadow.

{:id="Canvas.ExtendMovesOutsideCanvas" .boolean} *ExtendMovesOutsideCanvas*
: Determines whether moves can extend beyond the canvas borders.   Default is false. This should normally be false, and the property is provided for backwards compatibility.

{:id="Canvas.FillGap" .number} *FillGap*
: Extra pixels the flood fill spreads past the edge of the area, so that it reaches
 under soft, anti-aliased edges and leaves no light rim.

{:id="Canvas.FontSize" .number} *FontSize*
: Specifies the font size of text drawn on the Canvas.

{:id="Canvas.Height" .number .bo} *Height*
: Specifies the `Canvas`'s vertical height, measured in pixels.

{:id="Canvas.HeightPercent" .number .wo .bo} *HeightPercent*
: Specifies the `Canvas`'s vertical height as a percentage
 of the [`Screen`'s `Height`](userinterface.html#Screen.Height).

{:id="Canvas.Layers" .list .ro .bo} *Layers*
: The names of the layers, from the bottom to the top.

{:id="Canvas.Left" .number} *Left*
: Specifies the position of the Left edge of the component relative to an
 AbsoluteArrangement.

{:id="Canvas.LineWidth" .number} *LineWidth*
: Specifies the width of lines drawn on the Canvas.

{:id="Canvas.PaintColor" .color} *PaintColor*
: Specifies the paint color as an alpha-red-green-blue integer,
 i.e., `0xAARRGGBB`.  An alpha of `00` indicates fully
 transparent and `FF` means opaque.

{:id="Canvas.TapThreshold" .number} *TapThreshold*
: Specifies the movement threshold to differentiate a drag from a tap.

{:id="Canvas.TextAlignment" .number} *TextAlignment*
: Specifies the alignment of the canvas's text: center, normal
 (starting at the specified point in [`DrawText`](#Canvas.DrawText) or
 [`DrawTextAtAngle`](#Canvas.DrawTextAtAngle)),
 or opposite (ending at the specified point in
 [`DrawText`](#Canvas.DrawText) or
 [`DrawTextAtAngle`](#Canvas.DrawTextAtAngle)).

{:id="Canvas.Top" .number} *Top*
: Specifies the position of the Top edge of the component relative to an
 AbsoluteArrangement.

{:id="Canvas.Visible" .boolean} *Visible*
: Specifies whether the `Canvas` should be visible on the screen.  Value is `true`{:.logic.block}
 if the `Canvas` is showing and `false`{:.logic.block} if hidden.

{:id="Canvas.Width" .number .bo} *Width*
: Specifies the horizontal width of the `Canvas`, measured in pixels.

{:id="Canvas.WidthPercent" .number .wo .bo} *WidthPercent*
: Specifies the horizontal width of the `Canvas` as a percentage
 of the [`Screen`'s `Width`](userinterface.html#Screen.Width).

{:id="Canvas.WorldHeight" .number} *WorldHeight*
: The height of the game world in pixels. 0 means as tall as the canvas.

{:id="Canvas.WorldWidth" .number} *WorldWidth*
: The width of the game world in pixels. The world can be wider than the canvas, and the camera shows the part that fits on the screen. 0 means as wide as the canvas.

{:id="Canvas.ZIndex" .number} *ZIndex*
: Specifies the stacking order of the `Canvas`. A higher ZIndex is drawn on top where
 components overlap; the same ZIndex keeps the order of the arrangement.

### Events  {#Canvas-Events}

{:.events}

{:id="Canvas.Dragged"} Dragged(*startX*{:.number},*startY*{:.number},*prevX*{:.number},*prevY*{:.number},*currentX*{:.number},*currentY*{:.number},*draggedAnySprite*{:.boolean})
: When the user does a drag from one point (prevX, prevY) to
 another (x, y).  The pair (startX, startY) indicates where the
 user first touched the screen, and "draggedAnySprite" indicates whether a
 sprite is being dragged.

{:id="Canvas.Flung"} Flung(*x*{:.number},*y*{:.number},*speed*{:.number},*heading*{:.number},*xvel*{:.number},*yvel*{:.number},*flungSprite*{:.boolean})
: When a fling gesture (quick swipe) is made on the canvas: provides
 the (x,y) position of the start of the fling, relative to the upper
 left of the canvas. Also provides the speed (pixels per millisecond) and heading
 (-180 to 180 degrees) of the fling, as well as the x velocity and y velocity
 components of the fling's vector. The value "flungSprite" is true if a sprite
 was located near the the starting point of the fling gesture.

{:id="Canvas.TouchDown"} TouchDown(*x*{:.number},*y*{:.number})
: When the user begins touching the canvas (places finger on canvas and
 leaves it there): provides the (x,y) position of the touch, relative
 to the upper left of the canvas

{:id="Canvas.TouchUp"} TouchUp(*x*{:.number},*y*{:.number})
: When the user stops touching the canvas (lifts finger after a
 TouchDown event): provides the (x,y) position of the touch, relative
 to the upper left of the canvas

{:id="Canvas.Touched"} Touched(*x*{:.number},*y*{:.number},*touchedAnySprite*{:.boolean})
: When the user touches the canvas and then immediately lifts finger: provides
 the (x,y) position of the touch, relative to the upper left of the canvas.  TouchedAnySprite
 is true if the same touch also touched a sprite, and false otherwise.

### Methods  {#Canvas-Methods}

{:.methods}

{:id="Canvas.AddLayer" class="method"} <i/> AddLayer(*name*{:.text})
: Adds a transparent layer on top of the others and makes it the active layer.

{:id="Canvas.CenterCameraOn" class="method"} <i/> CenterCameraOn(*x*{:.number},*y*{:.number})
: Moves the camera so that the point (x, y) of the world is in the middle of the screen.

{:id="Canvas.Clear" class="method"} <i/> Clear()
: Clears the canvas, without removing the background image, if one
 was provided.

{:id="Canvas.ClearLayer" class="method"} <i/> ClearLayer(*name*{:.text})
: Erases everything drawn on one layer.

{:id="Canvas.DrawArc" class="method"} <i/> DrawArc(*left*{:.number},*top*{:.number},*right*{:.number},*bottom*{:.number},*startAngle*{:.number},*sweepAngle*{:.number},*useCenter*{:.boolean},*fill*{:.boolean})
: Draw an arc on Canvas, by drawing an arc from a specified oval (specified by left, top, right & bottom).
 Start angle is 0 when heading to the right, and increase when rotate clockwise.
 When useCenter is true, a sector will be drawed instead of an arc.
 When fill is true, a filled arc (or sector) will be drawed instead of just an outline.

{:id="Canvas.DrawCircle" class="method"} <i/> DrawCircle(*centerX*{:.number},*centerY*{:.number},*radius*{:.number},*fill*{:.boolean})
: Draws a circle (filled in) with the given radius centered at the given coordinates on the
 Canvas.

{:id="Canvas.DrawLine" class="method"} <i/> DrawLine(*x1*{:.number},*y1*{:.number},*x2*{:.number},*y2*{:.number})
: Draws a line between the given coordinates on the canvas.

{:id="Canvas.DrawPoint" class="method"} <i/> DrawPoint(*x*{:.number},*y*{:.number})
: Draws a point at the given coordinates on the canvas.

{:id="Canvas.DrawShape" class="method"} <i/> DrawShape(*pointList*{:.list},*fill*{:.boolean})
: Draws a shape on the canvas.
 pointList should be a list contains sub-lists with two number which represents a coordinate.
 The first point and last point does not need to be the same. e.g. ((x1 y1) (x2 y2) (x3 y3))
 When fill is true, the shape will be filled.

{:id="Canvas.DrawText" class="method"} <i/> DrawText(*text*{:.text},*x*{:.number},*y*{:.number})
: Draws the specified text relative to the specified coordinates
 using the values of the [`FontSize`](#Canvas.FontSize) and
 [`TextAlignment`](#Canvas.TextAlignment) properties.

{:id="Canvas.DrawTextAtAngle" class="method"} <i/> DrawTextAtAngle(*text*{:.text},*x*{:.number},*y*{:.number},*angle*{:.number})
: Draws the specified text starting at the specified coordinates
 at the specified angle using the values of the [`FontSize`](#Canvas.FontSize) and
 [`TextAlignment`](#Canvas.TextAlignment) properties.

{:id="Canvas.FloodFill" class="method"} <i/> FloodFill(*x*{:.number},*y*{:.number},*color*{:.color},*tolerance*{:.number})
: Paints the area around (x, y) that has the same color, like a paint bucket.

{:id="Canvas.FollowSprite" class="method"} <i/> FollowSprite(*sprite*{:.component})
: Makes the camera follow a sprite, keeping it in the middle of the screen as far as the world allows.

{:id="Canvas.GetBackgroundPixelColor" class="method returns color"} <i/> GetBackgroundPixelColor(*x*{:.number},*y*{:.number})
: Gets the color of the given pixel, ignoring sprites.

{:id="Canvas.GetPixelColor" class="method returns color"} <i/> GetPixelColor(*x*{:.number},*y*{:.number})
: Gets the color of the given pixel, including sprites.

{:id="Canvas.MergeLayerDown" class="method"} <i/> MergeLayerDown(*name*{:.text})
: Draws a layer onto the layer below it and removes it.

{:id="Canvas.MoveLayer" class="method"} <i/> MoveLayer(*name*{:.text},*position*{:.number})
: Moves a layer to a position in the stack: 1 is the bottom.

{:id="Canvas.Redo" class="method"} <i/> Redo()
: Redoes the last step that Undo took back.

{:id="Canvas.RemoveLayer" class="method"} <i/> RemoveLayer(*name*{:.text})
: Removes a layer and what is drawn on it. The base layer cannot be removed.

{:id="Canvas.RenameLayer" class="method"} <i/> RenameLayer(*name*{:.text},*newName*{:.text})
: Renames a layer.

{:id="Canvas.Save" class="method returns text"} <i/> Save()
: Saves a picture of this Canvas to the device's external storage.
 If an error occurs, the Screen's ErrorOccurred event will be called.

{:id="Canvas.SaveAs" class="method returns text"} <i/> SaveAs(*fileName*{:.text})
: Saves a picture of this Canvas to the device's external storage in the file
 named fileName. fileName must end with one of ".jpg", ".jpeg", or ".png"
 (which determines the file type: JPEG, or PNG).

{:id="Canvas.ScreenToWorldX" class="method returns number"} <i/> ScreenToWorldX(*x*{:.number})
: Converts an x position on the screen to the world.

{:id="Canvas.ScreenToWorldY" class="method returns number"} <i/> ScreenToWorldY(*y*{:.number})
: Converts a y position on the screen to the world.

{:id="Canvas.SetBackgroundPixelColor" class="method"} <i/> SetBackgroundPixelColor(*x*{:.number},*y*{:.number},*color*{:.color})
: Sets the color of the given pixel.  This has no effect if the
 coordinates are out of bounds.

{:id="Canvas.SetLayerOpacity" class="method"} <i/> SetLayerOpacity(*name*{:.text},*opacity*{:.number})
: Sets how opaque a layer is, from 0 (invisible) to 100 (solid).

{:id="Canvas.SetLayerVisible" class="method"} <i/> SetLayerVisible(*name*{:.text},*visible*{:.boolean})
: Shows or hides a layer.

{:id="Canvas.StopFollowing" class="method"} <i/> StopFollowing()
: Stops the camera from following a sprite.

{:id="Canvas.Undo" class="method"} <i/> Undo()
: Undoes the last drawing step on the Canvas.

## ImageSprite  {#ImageSprite}

A 'sprite' that can be placed on a [`Canvas`](#Canvas), where it can react to touches and drags,
 interact with other sprites ([`Ball`](#Ball)s and other `ImageSprite`s) and the edge of the
 `Canvas`, and move according to its property values. Its appearance is that of the image
 specified in its [`Picture`](#ImageSprite.Picture) property (unless its [`Visible`](#ImageSprite.Visible) property is
 `false`{:.logic.block}.

 To have an `ImageSprite` move 10 pixels to the left every 1000 milliseconds (one second), for
 example, you would set the [`Speed`](#ImageSprite.Speed) property to 10 [pixels], the [`Interval`](#ImageSprite.Interval)
 property to 1000 [milliseconds], the [`Heading`](#ImageSprite.Heading) property to 180 [degrees], and the
 [`Enabled`](#ImageSprite.Enabled) property to `true`{:.logic.block}. A sprite whose [`Rotates`](#ImageSprite.Rotates)
 property is `true`{:.logic.block} will rotate its image as the sprite's heading changes.
 *Checking for collisions with a rotated sprite currently checks the sprite's unrotated position
 so that collision checking will be inaccurate for tall narrow or short wide sprites that are
 rotated.* Any of the sprite properties can be changed at any time under program control.



### Properties  {#ImageSprite-Properties}

{:.properties}

{:id="ImageSprite.Animated" .boolean} *Animated*
: Controls whether an animated GIF image is playing. Setting to true resumes animation; setting to false pauses at the current frame. Has no effect on non-animated images.

{:id="ImageSprite.Costume" .number .bo} *Costume*
: The number of the costume shown now, starting at 1.

{:id="ImageSprite.CostumeCount" .number .ro .bo} *CostumeCount*
: The number of costumes.

{:id="ImageSprite.CostumeInterval" .number} *CostumeInterval*
: How long each costume is shown, in milliseconds, while CostumesPlaying is on.

{:id="ImageSprite.Costumes" .text} *Costumes*
: The pictures (costumes) of this sprite, separated by commas. Turn on CostumesPlaying to show them one after the other, like the frames of an animation.

{:id="ImageSprite.CostumesPlaying" .boolean} *CostumesPlaying*
: Whether the costumes are shown one after the other.

{:id="ImageSprite.Enabled" .boolean} *Enabled*
: Controls whether the `ImageSprite` moves when its speed is non-zero.

{:id="ImageSprite.FlipHorizontal" .boolean} *FlipHorizontal*
: Shows the picture mirrored, so a character can face left or right with one picture.

{:id="ImageSprite.Heading" .number} *Heading*
: The `ImageSprite`'s heading in degrees above the positive x-axis. Zero degrees is toward the right
 of the screen; 90 degrees is toward the top of the screen.

{:id="ImageSprite.Height" .number .bo} *Height*
: The height of the ImageSprite in pixels.

{:id="ImageSprite.Interval" .number} *Interval*
: The interval in milliseconds at which the `ImageSprite`'s position is updated. For example, if the
 `Interval` is 50 and the [`Speed`](#ImageSprite.Speed) is 10, then the `ImageSprite` will move 10 pixels
 every 50 milliseconds.

{:id="ImageSprite.MarkOrigin" .text .wo} *MarkOrigin*
: Mark the origin of ImageSprite using a draggable marker.

{:id="ImageSprite.OriginX" .number} *OriginX*
: Horizontal unit coordinate of the origin with respect to left edge. Permitted values in [0, 1].
 A value of 0.0 means the origin lies on the left edge, 0.5 means the origin lies in the middle
 and 1.0 means the origin is on the right edge.

{:id="ImageSprite.OriginY" .number} *OriginY*
: Vertical unit coordinate of the origin with respect to top edge. Permitted values in [0, 1].
 A value of 0.0 means the origin lies on the top edge, 0.5 means the origin lies in the middle
 and 1.0 means the origin is on the bottom edge.

{:id="ImageSprite.Picture" .text} *Picture*
: Specifies the path of the sprite's picture.

{:id="ImageSprite.Rotates" .boolean} *Rotates*
: If true, the sprite image rotates to match the sprite's heading. If false, the sprite image
 does not rotate when the sprite changes heading. The sprite rotates around its origin.

{:id="ImageSprite.Speed" .number} *Speed*
: The speed at which the `ImageSprite` moves. The `ImageSprite` moves this many pixels every
 [`Interval`](#ImageSprite.Interval) milliseconds if [`Enabled`](#ImageSprite.Enabled) is `true`{:.logic.block}.

{:id="ImageSprite.Visible" .boolean} *Visible*
: Sets whether sprite should be visible.

{:id="ImageSprite.Width" .number .bo} *Width*
: The width of the ImageSprite in pixels.

{:id="ImageSprite.X" .number} *X*
: The horizontal coordinate of the origin of the ImageSprite, increasing as the ImageSprite moves right.

{:id="ImageSprite.Y" .number} *Y*
: The vertical coordinate of the origin of the ImageSprite, increasing as the ImageSprite moves down.

{:id="ImageSprite.Z" .number} *Z*
: How the ImageSprite should be layered relative to other Balls and ImageSprites, with higher-numbered layers in front of lower-numbered layers.

### Events  {#ImageSprite-Events}

{:.events}

{:id="ImageSprite.CollidedWith"} CollidedWith(*other*{:.component})
: Event handler called when two enabled sprites ([`Ball`](#Ball)s or [`ImageSprite`](#ImageSprite)s)
 collide. Note that checking for collisions with a rotated `ImageSprite` currently
 checks against its unrotated position. Therefore, collision
 checking will be inaccurate for tall narrow or short wide sprites that are
 rotated.

{:id="ImageSprite.Dragged"} Dragged(*startX*{:.number},*startY*{:.number},*prevX*{:.number},*prevY*{:.number},*currentX*{:.number},*currentY*{:.number})
: Event handler for Dragged events.  On all calls, the starting coordinates
 are where the screen was first touched, and the "current" coordinates
 describe the endpoint of the current line segment.  On the first call
 within a given drag, the "previous" coordinates are the same as the
 starting coordinates; subsequently, they are the "current" coordinates
 from the prior call. Note that the `ImageSprite` won't actually move
 anywhere in response to the Dragged event unless
 [`MoveTo`](#ImageSprite.MoveTo) is specifically called.

{:id="ImageSprite.EdgeReached"} EdgeReached(*edge*{:.number})
: Event handler called when the `ImageSprite` reaches an `edge`{:.variable.block} of the screen.
 If [`Bounce`](#ImageSprite.Bounce) is then called with that edge, the sprite will appear to bounce off
 of the edge it reached. Edge here is represented as an integer that indicates one of eight
 directions north(1), northeast(2), east(3), southeast(4), south (-1), southwest(-2), west(-3),
 and northwest(-4).

{:id="ImageSprite.Flung"} Flung(*x*{:.number},*y*{:.number},*speed*{:.number},*heading*{:.number},*xvel*{:.number},*yvel*{:.number})
: When a fling gesture (quick swipe) is made on the sprite: provides
 the (x,y) position of the start of the fling, relative to the upper
 left of the canvas. Also provides the speed (pixels per millisecond) and heading
 (-180 to 180 degrees) of the fling, as well as the x velocity and y velocity
 components of the fling's vector.

{:id="ImageSprite.NoLongerCollidingWith"} NoLongerCollidingWith(*other*{:.component})
: Event indicating that a pair of sprites are no longer colliding.

{:id="ImageSprite.TouchDown"} TouchDown(*x*{:.number},*y*{:.number})
: When the user begins touching the sprite (places finger on sprite and
 leaves it there): provides the (x,y) position of the touch, relative
 to the upper left of the canvas

{:id="ImageSprite.TouchUp"} TouchUp(*x*{:.number},*y*{:.number})
: When the user stops touching the sprite (lifts finger after a
 TouchDown event): provides the (x,y) position of the touch, relative
 to the upper left of the canvas.

{:id="ImageSprite.Touched"} Touched(*x*{:.number},*y*{:.number})
: When the user touches the sprite and then immediately lifts finger: provides
 the (x,y) position of the touch, relative to the upper left of the canvas.

### Methods  {#ImageSprite-Methods}

{:.methods}

{:id="ImageSprite.Bounce" class="method"} <i/> Bounce(*edge*{:.number})
: Makes this `ImageSprite` bounce, as if off a wall. For normal bouncing, the `edge` argument should
 be the one returned by [`EdgeReached`](#ImageSprite.EdgeReached).

{:id="ImageSprite.CollidingWith" class="method returns boolean"} <i/> CollidingWith(*other*{:.component})
: Indicates whether a collision has been registered between this `ImageSprite`
 and the passed `other` sprite.

{:id="ImageSprite.MoveIntoBounds" class="method"} <i/> MoveIntoBounds()
: Moves the sprite back in bounds if part of it extends out of bounds,
 having no effect otherwise. If the sprite is too wide to fit on the
 canvas, this aligns the left side of the sprite with the left side of the
 canvas. If the sprite is too tall to fit on the canvas, this aligns the
 top side of the sprite with the top side of the canvas.

{:id="ImageSprite.MoveTo" class="method"} <i/> MoveTo(*x*{:.number},*y*{:.number})
: Moves the ImageSprite so that its origin is at the specified `x` and `y` coordinates.

{:id="ImageSprite.MoveToPoint" class="method"} <i/> MoveToPoint(*coordinates*{:.list})
: Moves the ImageSprite so that its origin is at the specified x and y coordinates.

{:id="ImageSprite.NextCostume" class="method"} <i/> NextCostume()
: Shows the next costume (after the last one comes the first).

{:id="ImageSprite.PlayCostumes" class="method"} <i/> PlayCostumes(*costumeNames*{:.text},*interval*{:.number})
: Changes the costumes and plays them, showing each one for interval milliseconds. Use it to change animations, for example from walking to jumping.

{:id="ImageSprite.PointInDirection" class="method"} <i/> PointInDirection(*x*{:.number},*y*{:.number})
: Turns this `ImageSprite` to point toward the point with the coordinates `(x, y)`.

{:id="ImageSprite.PointTowards" class="method"} <i/> PointTowards(*target*{:.component})
: Turns this `ImageSprite` to point towards a given `target` sprite. The new heading will be parallel
 to the line joining the origins of the two sprites.

{:id="ImageSprite.ResetAnimation" class="method"} <i/> ResetAnimation()
: Resets the animation of an animated GIF image to the first frame. If the animation is playing it continues playing from the beginning; if paused it remains paused on the first frame.

{:id="ImageSprite.StopCostumes" class="method"} <i/> StopCostumes()
: Stops the costumes on the one shown now.

## ParallaxLayer  {#ParallaxLayer}

A background picture of a Canvas that moves slower than the game world, for a parallax effect:
 far mountains move little, near hills move more, and clouds can drift by themselves.



### Properties  {#ParallaxLayer-Properties}

{:.properties}

{:id="ParallaxLayer.Canvas" .component} *Canvas*
: The Canvas that shows this layer.

{:id="ParallaxLayer.DriftSpeed" .number} *DriftSpeed*
: Pixels per second that the layer moves by itself, like clouds. Negative values move it to the left.

{:id="ParallaxLayer.Height" .number} *Height*
: The height of the layer in pixels; the width follows the picture. 0 makes the layer as tall as the Canvas.

{:id="ParallaxLayer.Opacity" .number} *Opacity*
: From 0 (invisible) to 1 (solid).

{:id="ParallaxLayer.Picture" .text} *Picture*
: The picture of the layer. Pictures with transparent parts, such as mountains on a transparent sky, let the layers behind show through.

{:id="ParallaxLayer.RepeatX" .boolean} *RepeatX*
: Whether the picture repeats sideways to fill the whole Canvas.

{:id="ParallaxLayer.RepeatY" .boolean} *RepeatY*
: Whether the picture repeats up and down, for tall worlds such as a tower.

{:id="ParallaxLayer.ScrollFactor" .number} *ScrollFactor*
: How much the layer moves when the camera moves sideways: 0 stays still, 0.2 looks far away, 0.6 looks near and 1 moves with the world.

{:id="ParallaxLayer.ScrollFactorY" .number} *ScrollFactorY*
: How much the layer moves when the camera moves up or down.

{:id="ParallaxLayer.Top" .number} *Top*
: The distance in pixels from the top of the Canvas to the top of the layer.

{:id="ParallaxLayer.Visible" .boolean} *Visible*
: Whether the layer is drawn.

### Events  {#ParallaxLayer-Events}

{:.events}
None


### Methods  {#ParallaxLayer-Methods}

{:.methods}

{:id="ParallaxLayer.ResetDrift" class="method"} <i/> ResetDrift()
: Puts a layer that drifts back where it started.

## PhysicsWorld  {#PhysicsWorld}

Simple 2D physics for the sprites (Ball and ImageSprite) of a Canvas:
 gravity, mass, bounciness, friction, collision boxes and solid walls.

 Add a sprite with AddBody, choose its body type ("dynamic" falls and is
 pushed, "static" never moves, "kinematic" moves only by its velocity), and
 the world moves it about 60 times a second. Bodies do not rotate.



### Properties  {#PhysicsWorld-Properties}

{:.properties}

{:id="PhysicsWorld.Enabled" .boolean} *Enabled*
: When false, the world pauses and no body moves.

{:id="PhysicsWorld.GravityX" .number} *GravityX*
: Sideways gravity, in meters per second squared. Positive pulls right, like wind.

{:id="PhysicsWorld.GravityY" .number} *GravityY*
: Gravity pulling down, in meters per second squared. Earth is 9.8. Use 0 for a top-down game and a negative number to fall up.

{:id="PhysicsWorld.PixelsPerMeter" .number} *PixelsPerMeter*
: How many pixels make one meter. Bigger numbers make everything fall faster on screen.

{:id="PhysicsWorld.SolidEdges" .boolean} *SolidEdges*
: When true, bodies stay inside the Canvas and bounce off its edges.

### Events  {#PhysicsWorld-Events}

{:.events}

{:id="PhysicsWorld.Collision"} Collision(*spriteA*{:.component},*spriteB*{:.component})
: Two bodies started touching.

{:id="PhysicsWorld.HitEdge"} HitEdge(*sprite*{:.component},*edge*{:.number})
: A body touched an edge of the Canvas. Edge is 1 for the top, -1 for the bottom, 3 for the right and -3 for the left.

{:id="PhysicsWorld.TileTouched"} TileTouched(*sprite*{:.component},*tileMap*{:.component},*tile*{:.text},*column*{:.number},*row*{:.number})
: A body started touching a tile of a TileMap. Tile is the character of the tile; column and row start at 1. Use SetTile to remove a coin.

### Methods  {#PhysicsWorld-Methods}

{:.methods}

{:id="PhysicsWorld.AddBody" class="method"} <i/> AddBody(*sprite*{:.component},*bodyType*{:.text})
: Adds a Ball or ImageSprite to the world. Body type is "dynamic" (falls and gets pushed), "static" (never moves, for floors and walls) or "kinematic" (moves only by its velocity, for moving platforms).

{:id="PhysicsWorld.AddTileMap" class="method"} <i/> AddTileMap(*tileMap*{:.component})
: Adds a TileMap to the world. Its solid tiles become floors and walls, and TileTouched tells you when a body touches any tile, such as a coin.

{:id="PhysicsWorld.ApplyImpulse" class="method"} <i/> ApplyImpulse(*sprite*{:.component},*x*{:.number},*y*{:.number})
: Gives a body a push, for example a jump. The change in velocity is the push divided by the mass.

{:id="PhysicsWorld.Clear" class="method"} <i/> Clear()
: Removes every body from the world.

{:id="PhysicsWorld.HasBody" class="method returns boolean"} <i/> HasBody(*sprite*{:.component})
: True when the sprite has been added to the world.

{:id="PhysicsWorld.IsOnGround" class="method returns boolean"} <i/> IsOnGround(*sprite*{:.component})
: True when a body is standing on something, such as a floor or the bottom edge. Useful to allow a jump only from the ground.

{:id="PhysicsWorld.RemoveBody" class="method"} <i/> RemoveBody(*sprite*{:.component})
: Takes a sprite out of the world. It stays where it is.

{:id="PhysicsWorld.RemoveTileMap" class="method"} <i/> RemoveTileMap(*tileMap*{:.component})
: Takes a TileMap out of the world.

{:id="PhysicsWorld.SetBounciness" class="method"} <i/> SetBounciness(*sprite*{:.component},*bounciness*{:.number})
: Sets how much a body bounces, from 0 (no bounce) to 1 (bounces back at full speed). The default is 0.3.

{:id="PhysicsWorld.SetCollisionBox" class="method"} <i/> SetCollisionBox(*sprite*{:.component},*shape*{:.text},*width*{:.number},*height*{:.number},*offsetX*{:.number},*offsetY*{:.number})
: Sets the collision box of a body. Shape is "box" or "circle". Width and height are in pixels; use 0 to take the sprite's size. The offsets move the box from the center of the sprite.

{:id="PhysicsWorld.SetFriction" class="method"} <i/> SetFriction(*sprite*{:.component},*friction*{:.number})
: Sets how much a body slows down when it slides on another, from 0 (ice) to 1 (rubber). The default is 0.2.

{:id="PhysicsWorld.SetMass" class="method"} <i/> SetMass(*sprite*{:.component},*mass*{:.number})
: Sets how heavy a body is, in kilograms. Heavy bodies push light ones. The default is 1.

{:id="PhysicsWorld.SetVelocity" class="method"} <i/> SetVelocity(*sprite*{:.component},*vx*{:.number},*vy*{:.number})
: Sets the velocity of a body in pixels per second. Positive X goes right and positive Y goes down.

{:id="PhysicsWorld.VelocityX" class="method returns number"} <i/> VelocityX(*sprite*{:.component})
: The horizontal velocity of a body, in pixels per second.

{:id="PhysicsWorld.VelocityY" class="method returns number"} <i/> VelocityY(*sprite*{:.component})
: The vertical velocity of a body, in pixels per second.

## TileMap  {#TileMap}

A grid of tiles (ground, walls, coins, water...) drawn on a Canvas. Each tile is one character
 of the map; the Tiles property says which picture or color each character shows.



### Properties  {#TileMap-Properties}

{:.properties}

{:id="TileMap.Canvas" .component} *Canvas*
: The Canvas that shows this map.

{:id="TileMap.Columns" .number .ro .bo} *Columns*
: The number of columns.

{:id="TileMap.Map" .text} *Map*
: The level: one line of characters per row, a dot for an empty tile. Rows can also be separated by / .

{:id="TileMap.MapHeight" .number .ro .bo} *MapHeight*
: The height of the whole map in pixels.

{:id="TileMap.MapWidth" .number .ro .bo} *MapWidth*
: The width of the whole map in pixels.

{:id="TileMap.Rows" .number .ro .bo} *Rows*
: The number of rows.

{:id="TileMap.SolidTiles" .text} *SolidTiles*
: The characters of the tiles that are solid, like floors and walls, for example "#B". Bodies of the PhysicsWorld stand on them and cannot pass through.

{:id="TileMap.TileSize" .number} *TileSize*
: The width and height of each tile, in pixels.

{:id="TileMap.Tiles" .text} *Tiles*
: What each character of the map shows: a picture or a color, for example "#=ground.png; B=brick.png; W=#2196F3". Characters not listed are invisible.

{:id="TileMap.Visible" .boolean} *Visible*
: Whether the tiles are drawn. Hidden tiles are still solid.

### Events  {#TileMap-Events}

{:.events}
None


### Methods  {#TileMap-Methods}

{:.methods}

{:id="TileMap.ColumnAt" class="method returns number"} <i/> ColumnAt(*x*{:.number})
: The column (starting at 1) under an x position of the world.

{:id="TileMap.CountTiles" class="method returns number"} <i/> CountTiles(*tile*{:.text})
: Counts how many times a tile appears in the map.

{:id="TileMap.FindTiles" class="method returns list"} <i/> FindTiles(*tile*{:.text})
: Finds every place of a tile in the map. Returns a list of [column, row] pairs, for example to place enemies where the map has an E.

{:id="TileMap.FitWorldToMap" class="method"} <i/> FitWorldToMap()
: Makes the Canvas world exactly as big as this map, so the camera can scroll over all of it.

{:id="TileMap.GetTile" class="method returns text"} <i/> GetTile(*column*{:.number},*row*{:.number})
: The tile at a column and row (starting at 1). Returns an empty text for an empty tile or outside the map.

{:id="TileMap.IsSolidAt" class="method returns boolean"} <i/> IsSolidAt(*x*{:.number},*y*{:.number})
: True when the point of the world (x, y) is on a solid tile.

{:id="TileMap.LoadMapFile" class="method"} <i/> LoadMapFile(*fileName*{:.text})
: Loads the map from a text file of the app's media, one line per row. Useful to keep one file per level.

{:id="TileMap.ReplaceTiles" class="method"} <i/> ReplaceTiles(*tile*{:.text},*newTile*{:.text})
: Replaces every tile of one kind with another, for example to turn markers into empty tiles.

{:id="TileMap.RowAt" class="method returns number"} <i/> RowAt(*y*{:.number})
: The row (starting at 1) under a y position of the world.

{:id="TileMap.SetTile" class="method"} <i/> SetTile(*column*{:.number},*row*{:.number},*tile*{:.text})
: Changes the tile at a column and row (starting at 1). Use an empty text to clear it, for example when a coin is collected.

{:id="TileMap.TileAt" class="method returns text"} <i/> TileAt(*x*{:.number},*y*{:.number})
: The tile under a point of the world, in pixels.

{:id="TileMap.TileX" class="method returns number"} <i/> TileX(*column*{:.number})
: The x position in the world of the left side of a column.

{:id="TileMap.TileY" class="method returns number"} <i/> TileY(*row*{:.number})
: The y position in the world of the top of a row.
