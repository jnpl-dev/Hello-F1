# Installing Exo 2
Download: https://fonts.google.com/specimen/Exo+2

## Android
Copy TTFs to app/src/main/res/font/exo2_regular.ttf and exo2_bold.ttf.
LIMITATION: Glance Text cannot load custom font files. Options:
1. Use Glance Text with FontFamily.SansSerif (default, do this first).
2. For headings and countdown only: draw text to a Bitmap with android.graphics.Canvas,
   Paint.typeface = ResourcesCompat.getFont(context, R.font.exo2_bold),
   then Image(ImageProvider(bitmap), contentDescription = theText).
Keep bitmaps small (widget memory limit) and convert sp to px.

## iOS (Scriptable)
Install the TTFs on the iPhone with a font installer app, then test:
  text.font = new Font("Exo2-Bold", 18)
NOT verified that widgets load installed fonts. If it falls back, use Font.boldSystemFont.
