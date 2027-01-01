package com.example.gl

import kotlin.math.cos
import kotlin.math.sin

/**
 * Dynamic animated vehicles including an iconic, sleek, high-detail
 * Soviet «Метеор» (Project 342E) hydrofoil flying above the Dnieper on
 * submerged swept wing foils with V-struts, aviation cockpit bubble,
 * panoramic tinted cabin windows, cobalt-blue stripe livery, and foaming spray wake!
 */
object TrafficMeshBuilder {

    private val TrainBlue = MatColor(0.14f, 0.34f, 0.62f, roughness = 0.32f, matType = 3f)
    private val TrainStripe = MatColor(0.95f, 0.78f, 0.22f, roughness = 0.35f, matType = 3f)
    private val TrainRoof = MatColor(0.68f, 0.70f, 0.74f, roughness = 0.55f, matType = 3f)
    private val TrainWindow = MatColor(1.0f, 0.88f, 0.60f, roughness = 0.15f, emissive = 1.0f, matType = 4f)
    private val DarkMetal = MatColor(0.18f, 0.20f, 0.22f, roughness = 0.42f, matType = 3f)
    private val Headlight = MatColor(1.0f, 0.96f, 0.82f, roughness = 0.1f, emissive = 1.0f, matType = 4f)
    private val Taillight = MatColor(1.0f, 0.18f, 0.16f, roughness = 0.1f, emissive = 1.0f, matType = 4f)
    private val GreenNav = MatColor(0.16f, 0.96f, 0.42f, roughness = 0.1f, emissive = 1.0f, matType = 4f)
    private val CarGlass = MatColor(0.14f, 0.24f, 0.36f, roughness = 0.12f, matType = 3f)

    // Iconic Soviet «Метеор» Project 342E livery palette
    private val MeteorWhite = MatColor(0.95f, 0.96f, 0.98f, roughness = 0.22f, matType = 3f)
    private val MeteorCobalt = MatColor(0.08f, 0.36f, 0.74f, roughness = 0.26f, matType = 3f)
    private val MeteorCrimson = MatColor(0.84f, 0.18f, 0.20f, roughness = 0.32f, matType = 3f)
    private val MeteorGlass = MatColor(0.10f, 0.22f, 0.34f, roughness = 0.08f, emissive = 0.22f, matType = 3f)
    private val FoilSteel = MatColor(0.46f, 0.52f, 0.58f, roughness = 0.28f, matType = 3f)
    private val SprayWhite = MatColor(0.92f, 0.96f, 1.00f, a = 0.68f, roughness = 0.85f, matType = 2f)
    private val WakeFoam = MatColor(0.86f, 0.93f, 0.99f, a = 0.46f, roughness = 0.90f, matType = 2f)
    private val BirdWhite = MatColor(0.94f, 0.94f, 0.92f, roughness = 0.7f, matType = 0f)

    data class DynamicMeshes(
        val trainLocomotive: GlMesh,
        val trainCarriage: GlMesh,
        val cars: List<GlMesh>,
        val bus: GlMesh,
        val meteorHydrofoil: GlMesh,
        val bird: GlMesh,
    ) {
        fun releaseAll() {
            trainLocomotive.release()
            trainCarriage.release()
            cars.forEach { it.release() }
            bus.release()
            meteorHydrofoil.release()
            bird.release()
        }
    }

    fun buildAll(): DynamicMeshes {
        val carPalette = listOf(
            MatColor(0.88f, 0.90f, 0.92f, roughness = 0.28f, matType = 3f),
            MatColor(0.76f, 0.18f, 0.18f, roughness = 0.28f, matType = 3f),
            MatColor(0.16f, 0.42f, 0.72f, roughness = 0.28f, matType = 3f),
            MatColor(0.92f, 0.68f, 0.18f, roughness = 0.30f, matType = 3f),
            MatColor(0.20f, 0.24f, 0.28f, roughness = 0.25f, matType = 3f),
        )
        return DynamicMeshes(
            trainLocomotive = buildLocomotive(),
            trainCarriage = buildCarriage(),
            cars = carPalette.map { buildCar(it) },
            bus = buildCityBus(),
            meteorHydrofoil = buildSovietMeteorHydrofoil(),
            bird = buildBird(),
        )
    }

    /**
     * Builds the sleek, unmistakable Soviet «Метеор» (Project 342E) hydrofoil riding
     * elevated on its submerged swept wing foils (~1.8 m above the Dnieper water surface!),
     * heading along +Z.
     */
    private fun buildSovietMeteorHydrofoil(): GlMesh {
        val mb = MeshBuilder(12_000)

        // Hull floats lifted cleanly above water on its hydrofoil struts!
        val liftY = 1.95f

        // Streamlined lofted hull stations: (z, halfWidth, yBottom, yTop)
        data class Station(val z: Float, val w: Float, val yBot: Float, val yTop: Float)
        val stations = listOf(
            Station(-16.5f, 2.35f, liftY + 0.15f, liftY + 2.05f), // wide sloped stern transom
            Station(-11.0f, 3.35f, liftY - 0.15f, liftY + 2.35f), // aft salon deck
            Station(-2.0f, 3.85f, liftY - 0.25f, liftY + 2.55f),  // widest beam amidships
            Station(6.5f, 3.60f, liftY - 0.15f, liftY + 2.45f),   // forward salon shoulder
            Station(12.5f, 2.35f, liftY + 0.15f, liftY + 2.10f),  // sleek bow narrowing
            Station(16.8f, 0.95f, liftY + 0.72f, liftY + 1.85f),  // tapered dolphin nose
            Station(19.0f, 0.14f, liftY + 1.18f, liftY + 1.48f),  // needle bow tip
        )

        fun ringFor(st: Station): List<Vec3> {
            val midY = (st.yBot + st.yTop) * 0.52f
            val keelY = st.yBot - 0.42f * (st.w / 3.85f)
            return listOf(
                Vec3(0f, keelY, st.z),
                Vec3(st.w * 0.72f, st.yBot, st.z),
                Vec3(st.w, midY, st.z),
                Vec3(st.w * 0.88f, st.yTop, st.z),
                Vec3(0f, st.yTop + 0.24f, st.z),
                Vec3(-st.w * 0.88f, st.yTop, st.z),
                Vec3(-st.w, midY, st.z),
                Vec3(-st.w * 0.72f, st.yBot, st.z),
            )
        }

        val rings = stations.map(::ringFor)
        for (i in 0 until rings.lastIndex) {
            val col = when {
                i == 0 -> MeteorWhite
                i == rings.lastIndex - 1 -> MeteorWhite
                else -> MeteorWhite
            }
            mb.addLoftRing(rings[i], rings[i + 1], col)
        }
        // Close stern transom
        val sternCenter = Vec3(0f, liftY + 1.05f, -16.5f)
        for (i in rings.first().indices) {
            val next = (i + 1) % rings.first().size
            mb.addTri(sternCenter, rings.first()[next], rings.first()[i], MeteorCobalt)
        }

        // Bold signature Soviet cobalt-blue cabin racing stripe & crimson waterline boot-top!
        for (side in floatArrayOf(-1f, 1f)) {
            mb.addBeam(Vec3(side * 3.86f, liftY + 1.55f, -10.8f), Vec3(side * 3.62f, liftY + 1.52f, 6.2f), 0.14f, 0.30f, MeteorCobalt)
            mb.addBeam(Vec3(side * 3.62f, liftY + 1.52f, 6.2f), Vec3(side * 2.28f, liftY + 1.32f, 12.6f), 0.12f, 0.25f, MeteorCobalt)
            mb.addBeam(Vec3(side * 3.35f, liftY + 1.38f, -10.8f), Vec3(side * 2.38f, liftY + 1.18f, -16.0f), 0.12f, 0.25f, MeteorCobalt)
            // Crimson lower waterline accent
            mb.addBeam(Vec3(side * 3.15f, liftY + 0.12f, -12.0f), Vec3(side * 2.95f, liftY + 0.18f, 9.5f), 0.14f, 0.16f, MeteorCrimson)
        }

        // Sleek aerodynamic low-slung passenger superstructure (aviation fuselage roof!)
        val superStations = listOf(
            Station(-11.8f, 2.15f, liftY + 2.15f, liftY + 3.45f),
            Station(-7.0f, 3.00f, liftY + 2.35f, liftY + 3.85f),
            Station(1.5f, 3.08f, liftY + 2.40f, liftY + 3.92f),
            Station(7.8f, 2.68f, liftY + 2.28f, liftY + 3.72f),
            Station(11.6f, 1.80f, liftY + 2.02f, liftY + 3.22f),
        )
        val sRings = superStations.map(::ringFor)
        for (i in 0 until sRings.lastIndex) {
            mb.addLoftRing(sRings[i], sRings[i + 1], MeteorGlass)
        }
        // White curved aerodynamic roof cap over passenger salon
        mb.addBoxCentered(0f, liftY + 4.02f, -0.8f, 5.45f, 0.42f, 18.6f, MeteorWhite)
        mb.addBoxCentered(0f, liftY + 3.85f, 9.8f, 3.85f, 0.36f, 4.2f, MeteorWhite)
        // Aluminum cabin window mullions creating the iconic Meteor side window rhythm!
        for (side in floatArrayOf(-1f, 1f)) {
            for (mz in -9..8 step 2) {
                val mw = if (mz > 6) 2.55f else 3.06f
                mb.addBoxCentered(side * mw, liftY + 3.08f, mz.toFloat(), 0.14f, 1.15f, 0.24f, MeteorWhite)
            }
        }

        // Raised forward aviation cockpit / wheelhouse bubble (the unmistakable Meteor forehead!)
        mb.addBoxCentered(0f, liftY + 4.65f, 6.2f, 3.05f, 1.25f, 4.4f, MeteorWhite)
        mb.addBoxCentered(0f, liftY + 4.72f, 8.38f, 2.65f, 0.72f, 0.22f, MeteorGlass)
        mb.addBoxCentered(1.54f, liftY + 4.72f, 6.5f, 0.18f, 0.65f, 2.8f, MeteorGlass)
        mb.addBoxCentered(-1.54f, liftY + 4.72f, 6.5f, 0.18f, 0.65f, 2.8f, MeteorGlass)
        // Sloped cobalt roof stripe on cockpit
        mb.addBoxCentered(0f, liftY + 5.30f, 6.1f, 2.4f, 0.16f, 4.0f, MeteorCobalt)

        // Swept radar & radio mast
        mb.addBeam(Vec3(0f, liftY + 5.35f, 5.2f), Vec3(0f, liftY + 7.65f, 3.8f), 0.12f, 0.16f, MeteorWhite)
        mb.addBoxCentered(0f, liftY + 7.15f, 4.1f, 1.75f, 0.14f, 0.18f, DarkMetal)
        // Navigational lights: port red, starboard green, bow searchlight, mast white
        mb.addIcoSphereApprox(-2.35f, liftY + 4.2f, 6.8f, 0.20f, 0.20f, 0.20f, Taillight, 3, 5)
        mb.addIcoSphereApprox(2.35f, liftY + 4.2f, 6.8f, 0.20f, 0.20f, 0.20f, GreenNav, 3, 5)
        mb.addIcoSphereApprox(0f, liftY + 4.25f, 8.6f, 0.26f, 0.26f, 0.26f, Headlight, 3, 5)
        mb.addIcoSphereApprox(0f, liftY + 7.82f, 3.72f, 0.22f, 0.22f, 0.22f, Headlight, 3, 5)

        // Aft turbine engine exhaust fairing / stylized tail fin deck
        mb.addBoxCentered(0f, liftY + 3.0f, -12.5f, 4.2f, 1.15f, 5.4f, MeteorWhite)
        mb.addBoxCentered(0f, liftY + 3.55f, -13.2f, 3.2f, 0.35f, 3.8f, MeteorCobalt)
        mb.addBoxCentered(0f, liftY + 2.45f, -15.6f, 1.55f, 0.65f, 1.4f, DarkMetal)

        // ====== SIGNATURE SUBMERGED HYDROFOIL WINGS (ПОДВОДНЫЕ КРЫЛЬЯ!) ======
        // 1. Wide swept FORWARD main wing foil slightly below the waterline + sleek V-struts
        mb.addBoxCentered(0f, 0.18f, 8.2f, 11.4f, 0.22f, 1.35f, FoilSteel)
        mb.addBeam(Vec3(-4.2f, 0.22f, 8.2f), Vec3(-2.65f, liftY + 0.35f, 8.6f), 0.14f, 0.42f, FoilSteel)
        mb.addBeam(Vec3(4.2f, 0.22f, 8.2f), Vec3(2.65f, liftY + 0.35f, 8.6f), 0.14f, 0.42f, FoilSteel)
        mb.addBeam(Vec3(-5.5f, 0.20f, 8.0f), Vec3(-4.85f, 1.35f, 8.3f), 0.10f, 0.25f, FoilSteel)
        mb.addBeam(Vec3(5.5f, 0.20f, 8.0f), Vec3(4.85f, 1.35f, 8.3f), 0.10f, 0.25f, FoilSteel)
        // Winglet tips slicing through surface
        mb.addBoxCentered(-5.7f, 0.48f, 8.1f, 0.22f, 0.85f, 1.15f, MeteorCrimson)
        mb.addBoxCentered(5.7f, 0.48f, 8.1f, 0.22f, 0.85f, 1.15f, MeteorCrimson)

        // 2. AFT stabilizer hydrofoil wing + angled rudder struts
        mb.addBoxCentered(0f, 0.14f, -11.6f, 9.6f, 0.20f, 1.15f, FoilSteel)
        mb.addBeam(Vec3(-3.4f, 0.18f, -11.6f), Vec3(-2.45f, liftY + 0.15f, -11.4f), 0.13f, 0.38f, FoilSteel)
        mb.addBeam(Vec3(3.4f, 0.18f, -11.6f), Vec3(2.45f, liftY + 0.15f, -11.4f), 0.13f, 0.38f, FoilSteel)
        mb.addBoxCentered(0f, 0.65f, -12.6f, 0.20f, 1.55f, 1.1f, DarkMetal)

        // 3. Crisp rooster-tail spray curtains bursting right off both front foil struts
        // (the long curving Kelvin V-wake and prop-wash foam are rendered live by the river shader!)
        for (side in floatArrayOf(-1f, 1f)) {
            mb.addTri(
                Vec3(side * 4.4f, 0.20f, 7.8f),
                Vec3(side * 6.8f, 1.35f, 2.2f),
                Vec3(side * 5.2f, 0.16f, 1.0f),
                SprayWhite,
            )
            mb.addTri(
                Vec3(side * 4.4f, 0.20f, 7.8f),
                Vec3(side * 5.2f, 0.16f, 1.0f),
                Vec3(side * 6.8f, 1.35f, 2.2f),
                SprayWhite,
            )
        }
        // Compact turbulent jet crest right at the aft hydrofoil strut
        mb.addQuad(
            Vec3(-1.3f, 0.30f, -13.2f),
            Vec3(1.3f, 0.30f, -13.2f),
            Vec3(2.4f, 0.18f, -20.5f),
            Vec3(-2.4f, 0.18f, -20.5f),
            SprayWhite,
        )

        return mb.uploadToGpu()
    }

    private fun buildLocomotive(): GlMesh {
        val mb = MeshBuilder(4096)
        mb.addBoxCentered(0f, 0.7f, 0f, 15.8f, 1.0f, 2.7f, DarkMetal)
        mb.addBoxCentered(0f, 2.45f, 0f, 16.4f, 2.65f, 2.95f, TrainBlue)
        mb.addBoxCentered(0f, 1.95f, 0f, 16.5f, 0.42f, 3.0f, TrainStripe)
        mb.addBoxCentered(0f, 3.95f, 0f, 15.6f, 0.48f, 2.6f, TrainRoof)
        mb.addBeam(Vec3(-2.5f, 4.2f, 0f), Vec3(-1.3f, 5.1f, 0f), 0.1f, 0.1f, DarkMetal)
        mb.addBeam(Vec3(-1.3f, 5.1f, 0f), Vec3(-2.4f, 5.95f, 0f), 0.08f, 0.08f, DarkMetal)
        mb.addBoxCentered(-2.4f, 6.0f, 0f, 0.16f, 0.12f, 1.6f, DarkMetal)
        mb.addBoxCentered(8.23f, 2.85f, 0f, 0.1f, 0.85f, 2.2f, TrainWindow)
        mb.addBoxCentered(8.26f, 1.65f, -0.95f, 0.14f, 0.36f, 0.38f, Headlight)
        mb.addBoxCentered(8.26f, 1.65f, 0.95f, 0.14f, 0.36f, 0.38f, Headlight)
        mb.addBoxCentered(8.26f, 3.52f, 0f, 0.14f, 0.32f, 0.40f, Headlight)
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
        for (wx in floatArrayOf(-1.35f, 1.35f)) {
            for (wz in floatArrayOf(-0.88f, 0.88f)) {
                mb.addBoxCentered(wx, 0.36f, wz, 0.68f, 0.68f, 0.24f, DarkMetal)
            }
        }
        for (wz in floatArrayOf(-0.62f, 0.62f)) {
            mb.addBoxCentered(2.22f, 0.75f, wz, 0.10f, 0.24f, 0.34f, Headlight)
            mb.addBoxCentered(-2.22f, 0.75f, wz, 0.10f, 0.22f, 0.34f, Taillight)
        }
        return mb.uploadToGpu()
    }

    private fun buildCityBus(): GlMesh {
        val mb = MeshBuilder(1536)
        val busBlue = MatColor(0.18f, 0.48f, 0.78f, roughness = 0.32f, matType = 3f)
        mb.addBoxCentered(0f, 1.65f, 0f, 9.8f, 2.55f, 2.45f, busBlue)
        mb.addBoxCentered(0f, 2.15f, 1.24f, 8.8f, 0.92f, 0.08f, TrainWindow)
        mb.addBoxCentered(0f, 2.15f, -1.24f, 8.8f, 0.92f, 0.08f, TrainWindow)
        mb.addBoxCentered(4.92f, 2.15f, 0f, 0.08f, 1.05f, 2.1f, TrainWindow)
        mb.addBoxCentered(0f, 2.98f, 0f, 9.4f, 0.22f, 2.25f, MeteorWhite)
        for (wz in floatArrayOf(-0.85f, 0.85f)) {
            mb.addBoxCentered(4.94f, 0.85f, wz, 0.12f, 0.30f, 0.38f, Headlight)
            mb.addBoxCentered(-4.94f, 0.85f, wz, 0.12f, 0.28f, 0.38f, Taillight)
        }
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
