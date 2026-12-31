package com.shivam.gamebooster.core.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.PathData
import androidx.compose.ui.unit.dp

private fun icon(name: String, block: PathBuilder.() -> Unit): ImageVector =
    ImageVector.Builder(name = name, defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
        .addPath(pathData = PathData(block), fill = SolidColor(Color.Black))
        .build()

private fun PathBuilder.poly(vararg pts: Float) {
    moveTo(pts[0], pts[1])
    var i = 2
    while (i < pts.size) { lineTo(pts[i], pts[i + 1]); i += 2 }
    close()
}
private fun PathBuilder.rect(x: Float, y: Float, w: Float, h: Float) =
    poly(x, y, x + w, y, x + w, y + h, x, y + h)
private fun PathBuilder.circle(cx: Float, cy: Float, r: Float) {
    moveTo(cx - r, cy)
    curveTo(cx - r, cy - r * 0.55f, cx - r * 0.55f, cy - r, cx, cy - r)
    curveTo(cx + r * 0.55f, cy - r, cx + r, cy - r * 0.55f, cx + r, cy)
    curveTo(cx + r, cy + r * 0.55f, cx + r * 0.55f, cy + r, cx, cy + r)
    curveTo(cx - r * 0.55f, cy + r, cx - r, cy + r * 0.55f, cx - r, cy)
    close()
}
private fun PathBuilder.ring(cx: Float, cy: Float, r: Float, t: Float) { circle(cx, cy, r); circle(cx, cy, r - t) }

object AppIcons {
    val Bolt = icon("bolt") { poly(13f,2f, 4f,14f, 11f,14f, 9f,22f, 20f,9f, 13f,9f) }
    val Rocket = icon("rocket") {
        poly(12f,2f, 16f,7f, 16f,14f, 12f,17f, 8f,14f, 8f,7f)
        poly(8f,11f, 4f,17f, 8f,16f); poly(16f,11f, 20f,17f, 16f,16f)
        poly(10f,18f, 12f,22f, 14f,18f); circle(12f,9f,2f)
    }
    val Gamepad = icon("gamepad") {
        poly(6f,8f, 18f,8f, 21f,16f, 18f,18f, 15f,15f, 9f,15f, 6f,18f, 3f,16f)
        rect(7f,11f,4f,1.6f); rect(8.2f,9.8f,1.6f,4f)
        circle(16f,11f,1.2f); circle(18f,13f,1.2f)
    }
    val Shield = icon("shield") { poly(12f,2f, 20f,5f, 20f,11f, 12f,22f, 4f,11f, 4f,5f) }
    val Crosshair = icon("crosshair") {
        ring(12f,12f,8f,2f); circle(12f,12f,1.8f)
        rect(11f,1f,2f,5f); rect(11f,18f,2f,5f); rect(1f,11f,5f,2f); rect(18f,11f,5f,2f)
    }
    val Target = icon("target") { ring(12f,12f,9f,2.4f); ring(12f,12f,5f,2.2f); circle(12f,12f,1.8f) }
    val Gauge = icon("gauge") {
        poly(3f,18f, 5f,9f, 12f,4f, 19f,9f, 21f,18f, 18f,18f, 16f,11f, 12f,8f, 8f,11f, 6f,18f)
        poly(12f,15f, 16f,9f, 17.5f,10f, 14f,16f); circle(12f,16f,2f)
    }
    val Flame = icon("flame") {
        poly(12f,2f, 15f,7f, 18f,10f, 18f,15f, 15f,20f, 12f,22f, 8f,20f, 6f,16f, 7f,11f, 10f,8f, 10f,12f, 12f,10f)
    }
    val Battery = icon("battery") { rect(2f,8f,18f,9f); rect(21f,11f,2f,3f); rect(4f,10f,10f,5f) }
    val Wifi = icon("wifi") {
        poly(2f,9f, 12f,3f, 22f,9f, 20f,11f, 12f,6f, 4f,11f)
        poly(5.5f,13f, 12f,9.5f, 18.5f,13f, 16.8f,15f, 12f,12.4f, 7.2f,15f)
        circle(12f,18f,2f)
    }
    val Trophy = icon("trophy") {
        poly(6f,3f, 18f,3f, 18f,9f, 12f,14f, 6f,9f)
        poly(6f,4f, 3f,4f, 4f,9f, 7f,10f); poly(18f,4f, 21f,4f, 20f,9f, 17f,10f)
        rect(11f,14f,2f,4f); rect(7f,18f,10f,3f)
    }
    val Chart = icon("chart") { rect(4f,12f,3.5f,8f); rect(10.2f,7f,3.5f,13f); rect(16.5f,3f,3.5f,17f) }
    val Sliders = icon("sliders") {
        rect(3f,6f,18f,2f); circle(9f,7f,2.6f)
        rect(3f,11f,18f,2f); circle(15f,12f,2.6f)
        rect(3f,16f,18f,2f); circle(7f,17f,2.6f)
    }
    val BellOff = icon("belloff") {
        poly(12f,3f, 17f,8f, 17f,15f, 20f,18f, 4f,18f, 7f,15f, 7f,8f)
        rect(10f,19f,4f,2.4f); poly(3f,4f, 5f,2.5f, 21f,19f, 19f,20.5f)
    }
    val Crown = icon("crown") { poly(3f,18f, 4f,7f, 9f,12f, 12f,5f, 15f,12f, 20f,7f, 21f,18f); rect(4f,19f,16f,2f) }
    val Play = icon("play") { poly(7f,4f, 20f,12f, 7f,20f) }
    val Gear = icon("gear") {
        ring(12f,12f,3.4f,2f)
        rect(11f,2f,2f,4f); rect(11f,18f,2f,4f); rect(2f,11f,4f,2f); rect(18f,11f,4f,2f)
        poly(5f,5f, 8f,6.5f, 6.5f,8f, 4f,7f); poly(19f,5f, 20f,7f, 17.5f,8f, 16f,6.5f)
        poly(5f,19f, 4f,17f, 6.5f,16f, 8f,17.5f); poly(19f,19f, 16f,17.5f, 17.5f,16f, 20f,17f)
    }
    val Home = icon("home") { poly(12f,3f, 22f,11f, 19f,11f, 19f,21f, 14f,21f, 14f,15f, 10f,15f, 10f,21f, 5f,21f, 5f,11f, 2f,11f) }
    val Grid = icon("grid") { rect(3f,3f,8f,8f); rect(13f,3f,8f,8f); rect(3f,13f,8f,8f); rect(13f,13f,8f,8f) }
    val Wrench = icon("wrench") { poly(20f,6f, 15f,11f, 18f,14f, 21f,11f, 21f,5f, 18f,4f, 15f,7f, 12f,10f, 5f,17f, 3f,21f, 7f,19f, 14f,12f) }
    val User = icon("user") { circle(12f,8f,4f); poly(4f,21f, 6f,15f, 18f,15f, 20f,21f) }
    val Star = icon("star") { poly(12f,2f, 15f,9f, 22f,9.5f, 17f,14f, 18.5f,21f, 12f,17.5f, 5.5f,21f, 7f,14f, 2f,9.5f, 9f,9f) }
    val Globe = icon("globe") { ring(12f,12f,9f,2f); rect(3f,11f,18f,2f); poly(12f,3f, 15f,7f, 15f,17f, 12f,21f, 9f,17f, 9f,7f, 11f,7f, 11f,17f, 13f,17f, 13f,7f) }
    val Timer = icon("timer") { ring(12f,13f,8f,2.2f); rect(10f,2f,4f,2.4f); poly(12f,13f, 12f,8f, 14f,8f, 14f,12f, 17f,14f, 16f,16f) }
    val Share = icon("share") { circle(6f,12f,3f); circle(18f,5f,3f); circle(18f,19f,3f); poly(8f,10.5f, 15.5f,6f, 16.5f,7.8f, 9f,12.2f); poly(9f,13.5f, 16.5f,17.5f, 15.5f,19.3f, 8f,15.2f) }
    val Search = icon("search") { ring(10f,10f,6.5f,2.4f); poly(15f,14.5f, 21f,20.5f, 19.5f,22f, 13.5f,16f) }
    val Check = icon("check") { poly(9f,16.5f, 4.5f,12f, 3f,13.5f, 9f,19.5f, 21f,7.5f, 19.5f,6f) }
    val Back = icon("back") { poly(15f,4f, 7f,12f, 15f,20f, 17f,18f, 11f,12f, 17f,6f) }
    val Close = icon("close") { poly(6f,4f, 12f,10f, 18f,4f, 20f,6f, 14f,12f, 20f,18f, 18f,20f, 12f,14f, 6f,20f, 4f,18f, 10f,12f, 4f,6f) }
    val Plus = icon("plus") { rect(11f,4f,2.4f,16f); rect(4f,10.8f,16f,2.4f) }
    val Copy = icon("copy") { rect(8f,8f,12f,13f); poly(16f,5f, 5f,5f, 5f,16f, 8f,16f, 8f,8f, 16f,8f) }
    val Moon = icon("moon") { poly(20f,15f, 14f,19f, 8f,17f, 5f,11f, 8f,5f, 13f,3f, 11f,8f, 13f,13f, 17f,14f) }
    val Sun = icon("sun") { circle(12f,12f,4.5f); rect(11f,2f,2f,3.5f); rect(11f,18.5f,2f,3.5f); rect(2f,11f,3.5f,2f); rect(18.5f,11f,3.5f,2f) }
    val Camera = icon("camera") { rect(3f,7f,18f,13f); poly(8f,7f, 10f,4f, 14f,4f, 16f,7f); ring(12f,13.5f,3.6f,2f) }
    val Image = icon("image") { rect(3f,4f,18f,16f); circle(8.5f,9f,1.8f); poly(5f,18f, 10f,12f, 13f,15f, 16f,11f, 19f,18f) }
    val Heart = icon("heart") { poly(12f,21f, 4f,13f, 4f,7f, 8f,4f, 12f,7f, 16f,4f, 20f,7f, 20f,13f) }
    val Refresh = icon("refresh") { poly(20f,12f, 18f,6f, 12f,3f, 6f,6f, 4f,11f, 7f,11f, 9f,7.5f, 12.5f,6f, 16f,8f, 17.5f,12f); poly(4f,12f, 6f,18f, 12f,21f, 18f,18f, 20f,13f, 17f,13f, 15f,16.5f, 11.5f,18f, 8f,16f, 6.5f,12f) }
    val Eye = icon("eye") { poly(2f,12f, 7f,5f, 17f,5f, 22f,12f, 17f,19f, 7f,19f); circle(12f,12f,3f) }
    val Storage = icon("storage") { rect(3f,5f,18f,6f); rect(3f,13f,18f,6f); circle(7f,8f,1.3f); circle(7f,16f,1.3f) }
    val Chip = icon("chip") { rect(7f,7f,10f,10f); rect(10f,10f,4f,4f); rect(11f,2f,2f,4f); rect(11f,18f,2f,4f); rect(2f,11f,4f,2f); rect(18f,11f,4f,2f) }
}
