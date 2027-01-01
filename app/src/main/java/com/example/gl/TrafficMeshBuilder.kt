package com.example.gl

/**
 * Reusable dynamic vehicle, train, river barge, and seagull meshes rendered
 * with live per-instance Model matrices each frame for silky 60 FPS animation.
 */
object TrafficMeshBuilder {

    private val TrainBlue = MatColor(0.14f, 0.34f, 0.62f, roughness = 0.32f, matType = 3f)
    private val TrainStripe = MatColor(0.95f, 0.78f, 0.22f, roughness = 0.35f, matType = 3f)
    private val TrainRoof = MatColor(0.68f, 0.70f, 0.74f, roughness = 0.55f, matType = 3f)
    private val TrainWindow = MatColor(1.0f, 0.88f, 0.60f, roughness = 0.15f, emissive = 1.0f, matType = 4f)
    private val DarkMetal = MatColor(0.18f, 0.20f, 0.22f, roughness = 0.45f, matType = 3f)
    private val Headlight = MatColor(1.0f, 0.95f, 0.78f, roughness = 0.1f, emissive = 1.0f, matType = 4f)
    private val Taillight = MatColor(1.0f, 0.18f, 0.16f, roughness = 0.1f, emissive = 1.0f, matType = 4f)
    private val CarGlass = MatColor(0.16f, 0.24f, 0.34f, roughness = 0.15f, matType = 3f)

    private val BargeHull = MatColor(0.24f, 0.27f, 0.32f, roughness = 0.65f, matType = 3f)
    private val BargeDeck = MatColor(0.66f, 0.34f, 0.22f, roughness = 0.72f, matType = 3f)
    private val BargeCabin = MatColor(0.92f, 0.92f, 0.90f, roughness = 0.50f, matType = 0f)
    private val WakeFoam = MatColor(0.88f, 0.94f, 0.98f, a = 0.55f, roughness = 0.9f, matType = 2f)
    private val BirdWhite = MatColor(0.94f, 0.94f, 0.92f, roughness = 0.7f, matType = 0f)

    data class DynamicMeshes(
        val trainLocomotive: GlMesh,
        val trainCarriage: GlMesh,
        val cars: List<GlMesh>,
        val bus: GlMesh,
        val riverBarge: GlMesh,
        val bird: GlMesh,
    ) {
        fun releaseAll() {
            trainLocomotive.release()
            trainCarriage.release()
            cars.forEach { it.release() }
            bus.release()
            riverBarge.release()
            bird.release()
        }
    }

    fun buildAll(): DynamicMeshes {
        val carPalette = listOf(
            MatColor(0.88f, 0.90f, 0.92f, roughness = 0.28f, matType = 3f), // silver-white
            MatColor(0.76f, 0.18f, 0.18f, roughness = 0.28f, matType = 3f), // crimson
            MatColor(0.16f, 0.42f, 0.72f, roughness = 0.28f, matType = 3f), // cobalt
            MatColor(0.92f, 0.68f, 0.18f, roughness = 0.30f, matType = 3f), // taxi amber
            MatColor(0.20f, 0.24f, 0.28f, roughness = 0.25f, matType = 3f), // graphite
        )
        return DynamicMeshes(
            trainLocomotive = buildLocomotive(),
            trainCarriage = buildCarriage(),
            cars = carPalette.map { buildCar(it) },
            bus = buildCityBus(),
            riverBarge = buildRiverBarge(),
            bird = buildBird(),
        )
    }

    private fun buildLocomotive(): GlMesh {
        val mb = MeshBuilder(4096)
        // Bogies / chassis
        mb.addBoxCentered(0f, 0.7f, 0f, 15.8f, 1.0f, 2.7f, DarkMetal)
        // Main body shell
        mb.addBoxCentered(0f, 2.45f, 0f, 16.4f, 2.65f, 2.95f, TrainBlue)
        // Classic yellow Ukrainian rail stripe
        mb.addBoxCentered(0f, 1.95f, 0f, 16.5f, 0.42f, 3.0f, TrainStripe)
        // Sloped roof fairing
        mb.addBoxCentered(0f, 3.95f, 0f, 15.6f, 0.48f, 2.6f, TrainRoof)
        // Pantograph reaching up toward catenary wire at +6.0 m above rail!
        mb.addBeam(Vec3(-2.5f, 4.2f, 0f), Vec3(-1.3f, 5.1f, 0f), 0.1f, 0.1f, DarkMetal)
        mb.addBeam(Vec3(-1.3f, 5.1f, 0f), Vec3(-2.4f, 5.95f, 0f), 0.08f, 0.08f, DarkMetal)
        mb.addBoxCentered(-2.4f, 6.0f, 0f, 0.16f, 0.12f, 1.6f, DarkMetal)
        // Glowing cab windows & triple headlight front (+X)
        mb.addBoxCentered(8.23f, 2.85f, 0f, 0.1f, 0.85f, 2.2f, TrainWindow)
        mb.addBoxCentered(8.26f, 1.65f, -0.95f, 0.14f, 0.36f, 0.38f, Headlight)
        mb.addBoxCentered(8.26f, 1.65f, 0.95f, 0.14f, 0.36f, 0.38f, Headlight)
        mb.addBoxCentered(8.26f, 3.52f, 0f, 0.14f, 0.32f, 0.40f, Headlight)
        // Rear taillights (-X)
        mb.addBoxCentered(-8.26f, 1.65f, -0.95f, 0.14f, 0.32f, 0.32f, Taillight)
        mb.addBoxCentered(-8.26f, 1.65f, 0.95f, 0.14f, 0.32f, 0.32f, Taillight)
        return mb.uploadToGpu()
    }

    private fun buildCarriage(): GlMesh {
        val mb = MeshBuilder(4096)
        mb.addBoxCentered(0f, 0.65f, 0f, 18.6f, 0.9f, 2.65f, DarkMetal)
        mb.addBoxCentered(0f, 2.4f, 0f, 19.4f, 2.6f, 2.92f, TrainBlue)
        mb.addBoxCentered(0f, 1.85f, 0f, 19.5f, 0.36f, 2.96f, TrainStripe)
        mb.addBoxCentered(0f, 3.88f, 0f, 19.0f, 0.45f, 2.62f, TrainRoof)
        // Warm illuminated passenger windows along both sides
        for (i in -3..3) {
            val wx = i * 2.4f
            mb.addBoxCentered(wx, 2.68f, 1.48f, 1.45f, 0.85f, 0.08f, TrainWindow)
            mb.addBoxCentered(wx, 2.68f, -1.48f, 1.45f, 0.85f, 0.08f, TrainWindow)
        }
        return mb.uploadToGpu()
    }

    private fun buildCar(bodyColor: MatColor): GlMesh {
        val mb = MeshBuilder(1024)
        mb.addBoxCentered(0f, 0.72f, 0f, 4.4f, 0.78f, 1.85f, bodyColor)
        mb.addBoxCentered(-0.25f, 1.38f, 0f, 2.35f, 0.62f, 1.66f, CarGlass)
        mb.addBoxCentered(-0.25f, 1.70f, 0f, 2.0f, 0.14f, 1.56f, bodyColor)
        // Wheels
        for (wx in floatArrayOf(-1.35f, 1.35f)) {
            for (wz in floatArrayOf(-0.88f, 0.88f)) {
                mb.addBoxCentered(wx, 0.36f, wz, 0.68f, 0.68f, 0.24f, DarkMetal)
            }
        }
        // Headlights (+X) & taillights (-X)
        for (wz in floatArrayOf(-0.62f, 0.62f)) {
            mb.addBoxCentered(2.22f, 0.75f, wz, 0.10f, 0.24f, 0.34f, Headlight)
            mb.addBoxCentered(-2.22f, 0.75f, wz, 0.10f, 0.22f, 0.34f, Taillight)
        }
        return mb.uploadToGpu()
    }

    private fun buildCityBus(): GlMesh {
        val mb = MeshBuilder(1536)
        val busYellow = MatColor(0.92f, 0.72f, 0.16f, roughness = 0.35f, matType = 3f)
        mb.addBoxCentered(0f, 1.65f, 0f, 9.8f, 2.55f, 2.45f, busYellow)
        mb.addBoxCentered(0f, 2.15f, 1.24f, 8.8f, 0.92f, 0.08f, TrainWindow)
        mb.addBoxCentered(0f, 2.15f, -1.24f, 8.8f, 0.92f, 0.08f, TrainWindow)
        mb.addBoxCentered(4.92f, 2.15f, 0f, 0.08f, 1.05f, 2.1f, TrainWindow)
        mb.addBoxCentered(0f, 2.98f, 0f, 9.4f, 0.22f, 2.25f, BargeCabin)
        for (wz in floatArrayOf(-0.85f, 0.85f)) {
            mb.addBoxCentered(4.94f, 0.85f, wz, 0.12f, 0.30f, 0.38f, Headlight)
            mb.addBoxCentered(-4.94f, 0.85f, wz, 0.12f, 0.28f, 0.38f, Taillight)
        }
        return mb.uploadToGpu()
    }

    private fun buildRiverBarge(): GlMesh {
        val mb = MeshBuilder(2048)
        // Wide cargo hull moving along +Z / -Z under central arch
        mb.addBoxCentered(0f, 0.95f, 0f, 8.4f, 2.6f, 34.0f, BargeHull)
        // Pointed bow (+Z)
        val bL = Vec3(-4.2f, -0.3f, 17.0f)
        val bR = Vec3(4.2f, -0.3f, 17.0f)
        val bT = Vec3(0f, -0.3f, 23.0f)
        val tL = Vec3(-4.2f, 2.25f, 17.0f)
        val tR = Vec3(4.2f, 2.25f, 17.0f)
        val tT = Vec3(0f, 2.4f, 23.5f)
        mb.addQuad(bL, bT, tT, tL, BargeHull)
        mb.addQuad(bT, bR, tR, tT, BargeHull)
        mb.addTri(tL, tT, tR, BargeDeck)
        // Cargo hatch covers
        mb.addBoxCentered(0f, 2.65f, 3.0f, 6.6f, 1.3f, 21.0f, BargeDeck)
        // Wheelhouse stern cabin
        mb.addBoxCentered(0f, 4.3f, -11.5f, 6.2f, 4.2f, 7.6f, BargeCabin)
        mb.addBoxCentered(0f, 5.7f, -7.65f, 4.6f, 1.25f, 0.12f, TrainWindow)
        mb.addBoxCentered(0f, 7.0f, -11.0f, 0.35f, 1.8f, 0.35f, DarkMetal)
        mb.addIcoSphereApprox(0f, 8.0f, -11.0f, 0.35f, 0.35f, 0.35f, Headlight, 3, 5)
        // Soft V-wake foam behind stern (-Z)
        mb.addQuad(Vec3(-4.5f, 0.25f, -17.0f), Vec3(4.5f, 0.25f, -17.0f), Vec3(10.5f, 0.15f, -44.0f), Vec3(-10.5f, 0.15f, -44.0f), WakeFoam)
        return mb.uploadToGpu()
    }

    private fun buildBird(): GlMesh {
        val mb = MeshBuilder(256)
        mb.addTri(Vec3(0f, 0f, 0.8f), Vec3(-2.1f, 0.55f, -0.4f), Vec3(0f, 0.1f, -0.5f), BirdWhite)
        mb.addTri(Vec3(0f, 0f, 0.8f), Vec3(0f, 0.1f, -0.5f), Vec3(2.1f, 0.55f, -0.4f), BirdWhite)
        mb.addTri(Vec3(0f, 0.1f, -0.5f), Vec3(-2.1f, 0.55f, -0.4f), Vec3(0f, 0f, 0.8f), BirdWhite)
        mb.addTri(Vec3(0f, 0.1f, -0.5f), Vec3(0f, 0f, 0.8f), Vec3(2.1f, 0.55f, -0.4f), BirdWhite)
        return mb.uploadToGpu()
    }
}
