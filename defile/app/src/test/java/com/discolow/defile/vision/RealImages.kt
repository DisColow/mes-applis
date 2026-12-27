package com.discolow.defile.vision

/** Charge une image des ressources de test (vraies captures vidéo). */
fun loadImage(path: String): Pixels {
    // javax.imageio n'est pas visible à la compilation des tests Android, mais existe à l'exécution.
    val url = Pixels::class.java.getResource(path) ?: error("image absente : $path")
    val img = Class.forName("javax.imageio.ImageIO").getMethod("read", java.net.URL::class.java).invoke(null, url)!!
    val c = img.javaClass
    val w = c.getMethod("getWidth").invoke(img) as Int
    val h = c.getMethod("getHeight").invoke(img) as Int
    val get = c.getMethod(
        "getRGB", Int::class.java, Int::class.java, Int::class.java, Int::class.java,
        IntArray::class.java, Int::class.java, Int::class.java,
    )
    return Pixels(w, h, get.invoke(img, 0, 0, w, h, null, 0, w) as IntArray)
}
