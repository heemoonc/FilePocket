package com.filepocket.app

internal data class BrowserPalette(
    val primary: Long, val onPrimary: Long, val background: Long, val surface: Long,
    val text: Long, val secondaryText: Long, val outline: Long, val selected: Long,
) {
    companion object {
        val Light = BrowserPalette(0xff4f46e5, 0xffffffff, 0xfff8fafc, 0xffffffff, 0xff0f172a, 0xff475569, 0xff64748b, 0xffe8ecff)
        val Dark = BrowserPalette(0xffa5b4fc, 0xff17204a, 0xff0f1117, 0xff171a23, 0xffeef0f7, 0xffb4bed0, 0xff8994aa, 0xff292f49)
    }
}

internal data class BrowserFileColors(val folder: Long, val image: Long, val video: Long, val audio: Long, val document: Long, val apk: Long, val folderFill: Long = 0xfffff0b7) {
    companion object {
        val Light = BrowserFileColors(0xff926d20, 0xff75629b, 0xffa2524b, 0xff366b80, 0xff366d9a, 0xff596579)
        val Dark = BrowserFileColors(0xff926d20, 0xffc9b5ef, 0xfff0aaa3, 0xff91cbde, 0xff9bcaf0, 0xffb9c4da)
    }
}
