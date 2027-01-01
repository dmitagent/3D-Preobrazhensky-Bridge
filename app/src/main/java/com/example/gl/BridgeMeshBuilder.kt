package com.example.gl

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Procedurally constructs the Preobrazhensky Bridge over the New Dnieper directly
 * inspired by real photographs, split into textured material buckets so each surface
 * renders with its own crisp 512×512 mipmapped OpenGL texture:
 *  - Aged sandy-ochre architectural concrete with solid barrel-vault arches & twin tall open-portal pylon towers rising high above the railway deck
 *  - Granite ashlar masonry pier plinths & hydrodynamic cutwaters
 *  - Textured asphalt roadway with lane markings & cantilevered sidewalks
 *  - Gravel railway ballast, sleepers, steel rails & authentic T-shaped lattice catenary masts
 *  - Khortytsia Precambrian granite cliffs, steppe grass & pine/oak groves
 */
object BridgeMeshBuilder {

    // Palette tuned directly to the real weathered concrete in photos 1, 2 & 3
    private val ConcreteWarmSun = MatColor(0.86f, 0.78f, 0.65f, roughness = 0.84f, stress = 0.55f, matType = 0f, uvScale = 0.048f)
    private val ConcreteArchFace = MatColor(0.88f, 0.80f, 0.67f, roughness = 0.80f, stress = 0.78f, matType = 0f, uvScale = 0.042f)
    private val ConcreteBarrelShadow = MatColor(0.56f, 0.53f, 0.48f, roughness = 0.90f, stress = 0.72f, matType = 0f, uvScale = 0.055f)
    private val ConcreteTrim = MatColor(0.92f, 0.85f, 0.73f, roughness = 0.74f, stress = 0.35f, matType = 0f, uvScale = 0.06f)
    private val ConcreteGallery = MatColor(0.66f, 0.62f, 0.56f, roughness = 0.88f, stress = 0.48f, matType = 0f, uvScale = 0.06f)
    private val ConcreteTower = MatColor(0.85f, 0.77f, 0.64f, roughness = 0.82f, stress = 0.40f, matType = 0f, uvScale = 0.052f)

    private val GranitePier = MatColor(0.76f, 0.74f, 0.70f, roughness = 0.86f, stress = 0.92f, matType = 1f, uvScale = 0.065f)
    private val GraniteWet = MatColor(0.42f, 0.44f, 0.46f, roughness = 0.46f, stress = 0.96f, matType = 1f, uvScale = 0.07f)

    private val Asphalt = MatColor(0.62f, 0.63f, 0.66f, roughness = 0.88f, stress = 0.38f, matType = 3f, uvScale = 0.14f)
    private val LaneMarking = MatColor(0.94f, 0.92f, 0.84f, roughness = 0.65f, stress = 0.0f, matType = 3f)
    private val SidewalkSlab = MatColor(0.76f, 0.72f, 0.65f, roughness = 0.84f, stress = 0.32f, matType = 0f, uvScale = 0.09f)
    private val RailBallast = MatColor(0.74f, 0.70f, 0.64f, roughness = 0.95f, stress = 0.42f, matType = 1f, uvScale = 0.18f)
    private val SteelDark = MatColor(0.24f, 0.27f, 0.30f, roughness = 0.36f, stress = 0.28f, matType = 3f)
    private val SteelRail = MatColor(0.72f, 0.76f, 0.80f, roughness = 0.20f, stress = 0.0f, matType = 3f)
    private val IronRailing = MatColor(0.20f, 0.22f, 0.25f, roughness = 0.42f, stress = 0.0f, matType = 3f)

    // Warm golden arcade lamps + crisp cool-white roadway pole stars (matching Photo 2!)
    private val WarmArcadeGlow = MatColor(1.00f, 0.79f, 0.42f, roughness = 0.18f, emissive = 1.0f, matType = 4f)
    private val CoolLampGlow = MatColor(0.92f, 0.97f, 1.00f, roughness = 0.15f, emissive = 1.0f, matType = 4f)
    private val BeaconRed = MatColor(1.00f, 0.26f, 0.20f, roughness = 0.20f, emissive = 1.0f, matType = 4f)

    // Khortytsia terrain & greenery
    private val CliffGraniteA = MatColor(0.74f, 0.68f, 0.60f, roughness = 0.92f, matType = 1f, uvScale = 0.032f)
    private val CliffGraniteB = MatColor(0.58f, 0.54f, 0.48f, roughness = 0.94f, matType = 1f, uvScale = 0.032f)
    private val GrassPlateau = MatColor(0.52f, 0.66f, 0.36f, roughness = 0.94f, matType = 2f, uvScale = 0.045f)
    private val GrassGolden = MatColor(0.72f, 0.66f, 0.38f, roughness = 0.95f, matType = 2f, uvScale = 0.045f)
    private val PineDark = MatColor(0.24f, 0.44f, 0.25f, roughness = 0.92f, matType = 2f, uvScale = 0.15f)
    private val PineMid = MatColor(0.32f, 0.54f, 0.28f, roughness = 0.90f, matType = 2f, uvScale = 0.15f)
    private val OakGreen = MatColor(0.38f, 0.58f, 0.28f, roughness = 0.90f, matType = 2f, uvScale = 0.14f)
    private val TreeTrunk = MatColor(0.36f, 0.26f, 0.18f, roughness = 0.95f, matType = 1f, uvScale = 0.2f)
    private val DistantCity = MatColor(0.60f, 0.62f, 0.66f, roughness = 0.85f, matType = 0f, uvScale = 0.04f)
    private val DistantWindow = MatColor(1.0f, 0.84f, 0.55f, roughness = 0.25f, emissive = 0.95f, matType = 4f)

    data class SceneMeshes(
        val concreteBridge: GlMesh,
        val granitePiers: GlMesh,
        val asphaltDeck: GlMesh,
        val ballastDeck: GlMesh,
        val detailsMetal: GlMesh,
        val lampsAndBeacons: GlMesh,
        val terrainRock: GlMesh,
        val terrainGrass: GlMesh,
        val trees: GlMesh,
        val skyline: GlMesh,
        val bridgeWireframe: GlLineMesh,
        val stressArrows: GlLineMesh,
        val waterGrid: SimplePosMesh,
        val skyDome: SimplePosMesh,
    ) {
        fun releaseAll() {
            concreteBridge.release()
            granitePiers.release()
            asphaltDeck.release()
            ballastDeck.release()
            detailsMetal.release()
            lampsAndBeacons.release()
            terrainRock.release()
            terrainGrass.release()
            trees.release()
            skyline.release()
            bridgeWireframe.release()
            stressArrows.release()
            waterGrid.release()
            skyDome.release()
        }
    }

    fun buildAll(): SceneMeshes {
        val concrete = MeshBuilder(140_000).apply { enableWireframeCapture(70_000) }
        val granite = MeshBuilder(24_000)
        val asphalt = MeshBuilder(12_000)
        val ballast = MeshBuilder(16_000)
        val metal = MeshBuilder(36_000)
        val lamps = MeshBuilder(20_000)
        val rock = MeshBuilder(40_000)
        val grass = MeshBuilder(40_000)
        val trees = MeshBuilder(45_000)
        val skyline = MeshBuilder(16_000)
        val arrows = MeshBuilder(8_000).apply { enableWireframeCapture(18_000) }

        buildPiersAndPylonTowers(concrete, granite, lamps)
        buildFourArchesWithBarrelVaults(concrete, arrows)
        buildApproachViaducts(concrete)
        buildLowerRoadDeck(concrete, asphalt, metal, lamps)
        buildUpperRailwayDeck(concrete, ballast, metal, lamps)
        buildKhortytsiaCliff(rock, grass, trees)
        buildLeftBankEmbankment(rock, grass, trees)
        buildDistantSkyline(skyline)

        return SceneMeshes(
            concreteBridge = concrete.uploadToGpu(),
            granitePiers = granite.uploadToGpu(),
            asphaltDeck = asphalt.uploadToGpu(),
            ballastDeck = ballast.uploadToGpu(),
            detailsMetal = metal.uploadToGpu(),
            lampsAndBeacons = lamps.uploadToGpu(),
            terrainRock = rock.uploadToGpu(),
            terrainGrass = grass.uploadToGpu(),
            trees = trees.uploadToGpu(),
            skyline = skyline.uploadToGpu(),
            bridgeWireframe = concrete.uploadWireframeToGpu(),
            stressArrows = arrows.uploadWireframeToGpu(),
            waterGrid = buildWaterGrid(),
            skyDome = buildSkyDome(),
        )
    }

    /**
     * Builds the monumental concrete piers with granite masonry waterline plinths,
     * pointed cutwaters, fluted vertical pilasters, and the signature TWIN TALL
     * OPEN-PORTAL PYLON TOWERS rising ~9.5 m above the upper railway deck (Photos 1–3!).
     */
    private fun buildPiersAndPylonTowers(concrete: MeshBuilder, granite: MeshBuilder, lamps: MeshBuilder) {
        val d = BridgeDimensions
        for ((idx, px) in d.PIER_XS.withIndex()) {
            val isShore = (idx == 0 || idx == d.PIER_XS.lastIndex)
            val baseHalfX = if (isShore) d.PIER_BASE_HALF_X + 2.6f else d.PIER_BASE_HALF_X
            val shaftHalfX = if (isShore) d.PIER_HALF_X + 1.9f else d.PIER_HALF_X

            // 1. Submerged granite footing & waterline ashlar masonry plinth
            granite.addBoxCentered(px, -4.5f, 0f, baseHalfX * 2.18f, 16.0f, d.PIER_HALF_Z * 2.14f, GraniteWet, false, 0.96f)

            // Hydrodynamic triangular cutwaters upstream (-Z) and downstream (+Z)
            val cwBottom = -10.0f
            val cwTop = d.PIER_CUTWATER_TOP_Y
            val cwTipZ = d.PIER_CUTWATER_HALF_Z
            for (side in floatArrayOf(-1f, 1f)) {
                val zBase = side * d.PIER_HALF_Z
                val zTip = side * cwTipZ
                val zCapTip = side * (cwTipZ - 1.3f)
                val bL = Vec3(px - baseHalfX, cwBottom, zBase)
                val bR = Vec3(px + baseHalfX, cwBottom, zBase)
                val bT = Vec3(px, cwBottom, zTip)
                val tL = Vec3(px - baseHalfX * 0.92f, cwTop, zBase)
                val tR = Vec3(px + baseHalfX * 0.92f, cwTop, zBase)
                val tT = Vec3(px, cwTop, zCapTip)
                val tSlope = Vec3(px, cwTop + 2.2f, zBase)
                if (side > 0f) {
                    granite.addQuad(bL, bT, tT, tL, GranitePier, 0.9f, 0.95f, 0.85f, 0.85f)
                    granite.addQuad(bT, bR, tR, tT, GranitePier, 0.95f, 0.9f, 0.85f, 0.85f)
                    granite.addTri(tL, tT, tSlope, GranitePier)
                    granite.addTri(tT, tR, tSlope, GranitePier)
                } else {
                    granite.addQuad(bT, bL, tL, tT, GranitePier, 0.95f, 0.9f, 0.85f, 0.85f)
                    granite.addQuad(bR, bT, tT, tR, GranitePier, 0.9f, 0.95f, 0.85f, 0.85f)
                    granite.addTri(tT, tL, tSlope, GranitePier)
                    granite.addTri(tR, tT, tSlope, GranitePier)
                }
            }

            // Dressed granite rusticated belt right above waterline (very prominent pale band in Photo 1!)
            granite.addBoxCentered(px, 5.1f, 0f, baseHalfX * 2.04f, 3.6f, d.PIER_HALF_Z * 2.10f, GranitePier, false, 0.92f)
            concrete.addBoxCentered(px, 7.0f, 0f, baseHalfX * 2.12f, 0.95f, d.PIER_HALF_Z * 2.18f, ConcreteTrim, true, 0.72f)

            // 2. Monumental sandy-ochre concrete pier shaft (springing -> lower deck)
            concrete.addBoxCentered(px, 21.8f, 0f, shaftHalfX * 2f, 29.8f, d.PIER_HALF_Z * 1.98f, ConcreteWarmSun, true, 0.82f)

            // Vertical pilasters, stepped cornices & ICONIC TWIN OPEN-PORTAL PYLON TOWERS above railway deck!
            for (zSide in floatArrayOf(-1f, 1f)) {
                val faceZ = zSide * (d.PIER_HALF_Z * 0.98f + 0.55f)
                // Fluted vertical pilaster strips up to lower deck
                concrete.addBoxCentered(px - shaftHalfX * 0.64f, 21.8f, faceZ, shaftHalfX * 0.58f, 29.8f, 1.35f, ConcreteArchFace, true, 0.68f)
                concrete.addBoxCentered(px + shaftHalfX * 0.64f, 21.8f, faceZ, shaftHalfX * 0.58f, 29.8f, 1.35f, ConcreteArchFace, true, 0.68f)
                // Stepped shadow cornice at lower roadway level
                concrete.addBoxCentered(px, 36.6f, zSide * (d.PIER_HALF_Z + 0.7f), shaftHalfX * 2.24f, 1.6f, 1.85f, ConcreteTrim, false, 0.50f)

                // Twin vertical shafts flanking the lower-to-upper deck arcade
                concrete.addBoxCentered(px - shaftHalfX * 0.62f, 44.6f, faceZ, shaftHalfX * 0.54f, 13.0f, 1.55f, ConcreteTower, true, 0.55f)
                concrete.addBoxCentered(px + shaftHalfX * 0.62f, 44.6f, faceZ, shaftHalfX * 0.54f, 13.0f, 1.55f, ConcreteTower, true, 0.55f)
                // Cornice band right below railway deck
                concrete.addBoxCentered(px, 49.4f, zSide * (d.PIER_HALF_Z + 0.55f), shaftHalfX * 2.18f, 1.75f, 1.9f, ConcreteTrim, false, 0.45f)

                // SIGNATURE TWIN OPEN-PORTAL PYLON TOWERS standing proudly ABOVE the railway deck (Y = 51 -> 62.2 m)!
                val towerZ = zSide * (d.PIER_HALF_Z + 0.35f)
                val towerW = shaftHalfX * 1.48f
                val legW = towerW * 0.24f
                val legOffset = towerW * 0.38f
                val towerBaseY = d.RAIL_BED_Y
                val towerTopY = d.RAIL_BED_Y + 9.4f
                val towerH = towerTopY - towerBaseY
                // Left & right stone legs leaving a real HOLLOW OPEN PORTAL right through the tower!
                concrete.addBoxCentered(px - legOffset, towerBaseY + towerH * 0.5f, towerZ, legW, towerH, 2.75f, ConcreteTower, true, 0.25f)
                concrete.addBoxCentered(px + legOffset, towerBaseY + towerH * 0.5f, towerZ, legW, towerH, 2.75f, ConcreteTower, true, 0.25f)
                // Heavy arched lintel & stepped neoclassical cap cornice
                concrete.addBoxCentered(px, towerTopY - 0.9f, towerZ, towerW, 1.85f, 2.85f, ConcreteTower, true, 0.22f)
                concrete.addBoxCentered(px, towerTopY + 0.45f, towerZ, towerW * 1.16f, 0.95f, 3.45f, ConcreteTrim, false, 0.20f)
                concrete.addBoxCentered(px, towerTopY + 1.2f, towerZ, towerW * 0.95f, 0.65f, 2.95f, ConcreteTrim, false, 0.18f)
                // Subtle warm glow inside each tower portal opening at night (Photo 2!)
                lamps.addBoxCentered(px, towerBaseY + towerH * 0.52f, towerZ, towerW * 0.44f, 0.45f, 0.6f, WarmArcadeGlow)

                // Red navigation warning beacon on river pier cutwater nose
                if (!isShore) {
                    granite.addCylinderY(px, zSide * (cwTipZ - 1.6f), cwTop, cwTop + 2.0f, 0.16f, 0.12f, 6, SteelDark)
                    lamps.addIcoSphereApprox(px, cwTop + 2.35f, zSide * (cwTipZ - 1.6f), 0.48f, 0.48f, 0.48f, BeaconRed, 4, 6)
                }
            }

            // Solid pier diaphragm wall under upper deck
            concrete.addBoxCentered(px, 47.4f, 0f, shaftHalfX * 2.0f, 3.2f, d.PIER_HALF_Z * 1.92f, ConcreteGallery, true, 0.48f)
            concrete.addBoxCentered(px, 44.6f, -d.PIER_HALF_Z * 0.90f, shaftHalfX * 1.94f, 12.6f, 1.6f, ConcreteWarmSun)
            concrete.addBoxCentered(px, 44.6f, d.PIER_HALF_Z * 0.90f, shaftHalfX * 1.94f, 12.6f, 1.6f, ConcreteWarmSun)
        }
    }

    /**
     * Builds the 4 sweeping monumental reinforced-concrete arches WITH the iconic
     * SOLID BARREL-VAULT UNDERSIDE (clearly visible in real Photos 1 & 3!) +
     * rhythmic dense vertical open-spandrel colonnades.
     */
    private fun buildFourArchesWithBarrelVaults(concrete: MeshBuilder, arrows: MeshBuilder) {
        val d = BridgeDimensions
        val ribSegments = 34
        val halfSpan = d.ARCH_HALF_SPAN_CLEAR
        val halfRibZ = d.RIB_WIDTH_Z * 0.5f

        for (spanIdx in 0 until d.ARCH_COUNT) {
            val centerX = (d.PIER_XS[spanIdx] + d.PIER_XS[spanIdx + 1]) * 0.5f

            // Outer sculpted sandy-ochre arch ribs (+Z and -Z)
            for (ribSide in floatArrayOf(-1f, 1f)) {
                val ribZ = ribSide * d.RIB_Z_OFFSET
                val zIn = ribZ - halfRibZ
                val zOut = ribZ + halfRibZ
                for (i in 0 until ribSegments) {
                    val u0 = -1f + 2f * i / ribSegments
                    val u1 = -1f + 2f * (i + 1) / ribSegments
                    val x0 = centerX + u0 * halfSpan
                    val x1 = centerX + u1 * halfSpan
                    val yIn0 = d.archIntradosY(u0)
                    val yOut0 = d.archExtradosY(u0)
                    val yIn1 = d.archIntradosY(u1)
                    val yOut1 = d.archExtradosY(u1)
                    val s0 = d.archStressFactor(u0)
                    val s1 = d.archStressFactor(u1)

                    concrete.addQuad(Vec3(x0, yIn0, zOut), Vec3(x1, yIn1, zOut), Vec3(x1, yOut1, zOut), Vec3(x0, yOut0, zOut), ConcreteArchFace, s0, s1, s1, s0, true)
                    concrete.addQuad(Vec3(x1, yIn1, zIn), Vec3(x0, yIn0, zIn), Vec3(x0, yOut0, zIn), Vec3(x1, yOut1, zIn), ConcreteArchFace, s1, s0, s0, s1, true)
                    concrete.addQuad(Vec3(x0, yOut0, zOut), Vec3(x1, yOut1, zOut), Vec3(x1, yOut1, zIn), Vec3(x0, yOut0, zIn), ConcreteTrim, s0, s1, s1, s0, false)
                    concrete.addQuad(Vec3(x1, yIn1, zOut), Vec3(x0, yIn0, zOut), Vec3(x0, yIn0, zIn), Vec3(x1, yIn1, zIn), ConcreteBarrelShadow, s1, s0, s0, s1, false)
                }
            }

            // SIGNATURE SOLID WIDE BARREL-VAULT CONCRETE SLAB connecting the twin ribs (Photo 1!)
            val vaultHalfZ = d.RIB_Z_OFFSET - halfRibZ + 0.15f
            for (i in 0 until ribSegments) {
                val u0 = -1f + 2f * i / ribSegments
                val u1 = -1f + 2f * (i + 1) / ribSegments
                val x0 = centerX + u0 * halfSpan
                val x1 = centerX + u1 * halfSpan
                val yIn0 = d.archIntradosY(u0) + 0.35f
                val yIn1 = d.archIntradosY(u1) + 0.35f
                val yTop0 = d.archExtradosY(u0) - 0.55f
                val yTop1 = d.archExtradosY(u1) - 0.55f
                val s0 = d.archStressFactor(u0) * 0.85f
                val s1 = d.archStressFactor(u1) * 0.85f
                // Deeply shaded concrete barrel vault soffit (gives monumental weight!)
                concrete.addQuad(
                    Vec3(x1, yIn1, vaultHalfZ),
                    Vec3(x0, yIn0, vaultHalfZ),
                    Vec3(x0, yIn0, -vaultHalfZ),
                    Vec3(x1, yIn1, -vaultHalfZ),
                    ConcreteBarrelShadow, s1, s0, s0, s1, false,
                )
                // Upper vault deck slab
                concrete.addQuad(
                    Vec3(x0, yTop0, vaultHalfZ),
                    Vec3(x1, yTop1, vaultHalfZ),
                    Vec3(x1, yTop1, -vaultHalfZ),
                    Vec3(x0, yTop0, -vaultHalfZ),
                    ConcreteGallery, s0, s1, s1, s0, false,
                )
            }

            // Animated force-flow compression vectors along the parabolic arch ribs
            for (ribSide in floatArrayOf(-1f, 1f)) {
                val zLine = ribSide * (d.RIB_Z_OFFSET + halfRibZ + 0.65f)
                for (step in 0 until 8) {
                    val sideSign = if (step < 4) -1f else 1f
                    val idx = if (step < 4) step else step - 4
                    val uStart = sideSign * (0.14f + idx * 0.21f)
                    val uEnd = sideSign * (0.14f + idx * 0.21f + 0.14f)
                    val x0 = centerX + uStart * halfSpan; val y0 = d.archCenterY(uStart)
                    val x1 = centerX + uEnd * halfSpan; val y1 = d.archCenterY(uEnd)
                    val stress = d.archStressFactor(uEnd)
                    val r = GlMath.lerp(0.25f, 1.0f, stress)
                    val g = GlMath.lerp(0.88f, 0.35f, stress)
                    val b = GlMath.lerp(0.98f, 0.16f, stress)
                    arrows.addLineSegment(x0, y0, zLine, x1, y1, zLine, r, g, b, 1f)
                    val dx = x1 - x0; val dy = y1 - y0
                    val len = kotlin.math.sqrt(dx * dx + dy * dy).coerceAtLeast(0.01f)
                    val ux = dx / len; val uy = dy / len
                    val nx = -uy; val ny = ux
                    arrows.addLineSegment(x1, y1, zLine, x1 - ux * 2.2f + nx * 1.1f, y1 - uy * 2.2f + ny * 1.1f, zLine, r, g, b, 1f)
                    arrows.addLineSegment(x1, y1, zLine, x1 - ux * 2.2f - nx * 1.1f, y1 - uy * 2.2f - ny * 1.1f, zLine, r, g, b, 1f)
                }
            }

            // Crisp dense square vertical open-spandrel colonnade (exact photo rhythm: 12 bays per span!)
            val colBays = 12
            for (cIdx in 1 until colBays) {
                val u = -1f + 2f * cIdx / colBays
                val x = centerX + u * halfSpan
                val archTopY = d.archExtradosY(u)
                val colW = 1.48f
                val colZ = 1.72f

                for (zSide in floatArrayOf(-1f, 1f)) {
                    val cz = zSide * d.RIB_Z_OFFSET
                    val lowerH = d.ROAD_GIRDER_BOTTOM_Y - archTopY + 0.55f
                    if (lowerH > 0.6f) {
                        concrete.addBoxCentered(x, archTopY + lowerH * 0.5f - 0.25f, cz, colW, lowerH, colZ, ConcreteWarmSun, true, d.archStressFactor(u) * 0.65f)
                        concrete.addBoxCentered(x, d.ROAD_GIRDER_BOTTOM_Y - 0.45f, cz, colW * 1.42f, 0.9f, colZ * 1.25f, ConcreteTrim)
                    }

                    // Slender upper railway colonnade pillar
                    val upperH = d.RAIL_GIRDER_BOTTOM_Y - d.ROAD_SURFACE_Y + 0.7f
                    concrete.addBoxCentered(x, d.ROAD_SURFACE_Y + upperH * 0.5f - 0.2f, cz, colW * 1.04f, upperH, colZ * 1.04f, ConcreteWarmSun, true, 0.58f)
                    concrete.addBoxCentered(x, d.RAIL_GIRDER_BOTTOM_Y - 0.55f, cz, colW * 1.62f, 1.1f, colZ * 1.24f, ConcreteTrim)
                }

                // Cross-beam diaphragm connecting tall lower spandrel columns
                if (d.ROAD_GIRDER_BOTTOM_Y - archTopY > 8.5f) {
                    concrete.addBoxCentered(x, (archTopY + d.ROAD_GIRDER_BOTTOM_Y) * 0.5f, 0f, 1.0f, 1.15f, d.RIB_Z_OFFSET * 2f - 1.0f, ConcreteGallery)
                }

                if (cIdx % 2 == 0) {
                    arrows.addLineSegment(x, d.RAIL_GIRDER_BOTTOM_Y - 0.5f, d.RIB_Z_OFFSET + 1.4f, x, archTopY + 0.8f, d.RIB_Z_OFFSET + 1.4f, 0.35f, 0.82f, 1.0f, 0.85f)
                }
            }

            // Iconic subtle arched lintels across the upper railway gallery bays (Photos 1–3!)
            val bayStep = (halfSpan * 2f) / colBays
            for (cIdx in 0 until colBays) {
                val bx0 = centerX - halfSpan + cIdx * bayStep
                val midX = bx0 + bayStep * 0.5f
                val subSteps = 6
                for (zSide in floatArrayOf(-1f, 1f)) {
                    val cz = zSide * d.RIB_Z_OFFSET
                    for (s in 0 until subSteps) {
                        val t0 = -1f + 2f * s / subSteps
                        val t1 = -1f + 2f * (s + 1) / subSteps
                        val x0 = midX + t0 * (bayStep * 0.5f - 0.65f)
                        val x1 = midX + t1 * (bayStep * 0.5f - 0.65f)
                        val drop0 = 1.65f * t0 * t0 + 0.35f
                        val drop1 = 1.65f * t1 * t1 + 0.35f
                        val yTop = d.RAIL_GIRDER_BOTTOM_Y + 0.1f
                        val zF = cz + 0.88f; val zB = cz - 0.88f
                        concrete.addQuad(Vec3(x0, yTop - drop0, zF), Vec3(x1, yTop - drop1, zF), Vec3(x1, yTop, zF), Vec3(x0, yTop, zF), ConcreteWarmSun)
                        concrete.addQuad(Vec3(x1, yTop - drop1, zB), Vec3(x0, yTop - drop0, zB), Vec3(x0, yTop, zB), Vec3(x1, yTop, zB), ConcreteGallery)
                        concrete.addQuad(Vec3(x1, yTop - drop1, zF), Vec3(x0, yTop - drop0, zF), Vec3(x0, yTop - drop0, zB), Vec3(x1, yTop - drop1, zB), ConcreteBarrelShadow)
                    }
                }
            }
        }
    }

    private fun buildApproachViaducts(concrete: MeshBuilder) {
        val d = BridgeDimensions
        for (side in floatArrayOf(-1f, 1f)) {
            val startX = side * 232f
            for (v in 0 until d.APPROACH_COUNT_PER_SIDE) {
                val xA = startX + side * (v * d.APPROACH_SPAN + 6f)
                val xB = startX + side * ((v + 1) * d.APPROACH_SPAN + 6f)
                val minX = minOf(xA, xB); val maxX = maxOf(xA, xB)
                val midX = (minX + maxX) * 0.5f
                val halfW = (maxX - minX) * 0.5f - 2.6f

                concrete.addBoxCentered(xB, 22.0f, 0f, 5.2f, 44.0f, d.PIER_HALF_Z * 1.92f, ConcreteWarmSun, true, 0.72f)
                concrete.addBoxCentered(xB, 44.6f, -d.PIER_HALF_Z * 0.85f, 4.6f, 12.6f, 1.8f, ConcreteTower)
                concrete.addBoxCentered(xB, 44.6f, d.PIER_HALF_Z * 0.85f, 4.6f, 12.6f, 1.8f, ConcreteTower)

                val segs = 12
                val archR = halfW * 0.96f
                val springY = 23.0f
                for (s in 0 until segs) {
                    val a0 = Math.PI.toFloat() * s / segs
                    val a1 = Math.PI.toFloat() * (s + 1) / segs
                    val px0 = midX - cos(a0) * archR; val px1 = midX - cos(a1) * archR
                    val py0 = springY + sin(a0) * 11.2f; val py1 = springY + sin(a1) * 11.2f
                    val yTop = d.ROAD_GIRDER_BOTTOM_Y + 0.2f
                    val zF = d.PIER_HALF_Z * 0.9f; val zB = -zF
                    concrete.addQuad(Vec3(px0, py0, zF), Vec3(px1, py1, zF), Vec3(px1, yTop, zF), Vec3(px0, yTop, zF), ConcreteWarmSun)
                    concrete.addQuad(Vec3(px1, py1, zB), Vec3(px0, py0, zB), Vec3(px0, yTop, zB), Vec3(px1, yTop, zB), ConcreteWarmSun)
                    concrete.addQuad(Vec3(px1, py1, zF), Vec3(px0, py0, zF), Vec3(px0, py0, zB), Vec3(px1, py1, zB), ConcreteBarrelShadow)
                }

                for (k in 0..2) {
                    val ux = minX + (maxX - minX) * (k / 2f)
                    for (zs in floatArrayOf(-1f, 1f)) {
                        concrete.addBoxCentered(ux, 43.2f, zs * d.RIB_Z_OFFSET, 1.65f, 10.6f, 1.9f, ConcreteWarmSun)
                    }
                }
            }
            val abX = side * (232f + d.APPROACH_COUNT_PER_SIDE * d.APPROACH_SPAN + 12f)
            concrete.addBoxCentered(abX, 26.0f, 0f, 16.0f, 52.0f, 18.0f, ConcreteWarmSun, true, 0.65f)
            concrete.addBoxCentered(abX, 52.2f, 0f, 16.8f, 2.2f, 18.8f, ConcreteTrim)
        }
    }

    private fun buildLowerRoadDeck(concrete: MeshBuilder, asphalt: MeshBuilder, metal: MeshBuilder, lamps: MeshBuilder) {
        val d = BridgeDimensions
        val xStart = d.BRIDGE_WEST_END
        val xEnd = d.BRIDGE_EAST_END
        val totalLen = xEnd - xStart
        val midX = (xStart + xEnd) * 0.5f

        concrete.addBoxCentered(midX, (d.ROAD_GIRDER_BOTTOM_Y + d.ROAD_SURFACE_Y) * 0.5f - 0.1f, 0f, totalLen, 2.0f, d.SIDEWALK_OUTER_HALF_Z * 2f - 0.6f, ConcreteWarmSun, true, 0.42f)
        asphalt.addBoxCentered(midX, d.ROAD_SURFACE_Y + 0.08f, 0f, totalLen, 0.16f, d.ROAD_CARRIAGEWAY_HALF_Z * 2f, Asphalt)

        for (side in floatArrayOf(-1f, 1f)) {
            val swInner = d.ROAD_CARRIAGEWAY_HALF_Z
            val swOuter = d.SIDEWALK_OUTER_HALF_Z
            concrete.addBoxCentered(midX, d.ROAD_SURFACE_Y + 0.22f, side * (swInner + swOuter) * 0.5f, totalLen, 0.44f, swOuter - swInner, SidewalkSlab)
            concrete.addBoxCentered(midX, d.ROAD_SURFACE_Y - 0.35f, side * (swOuter + 0.12f), totalLen, 1.35f, 0.36f, ConcreteTrim)
            val railZ = side * (swOuter - 0.15f)
            metal.addBoxCentered(midX, d.ROAD_SURFACE_Y + d.RAILING_HEIGHT + 0.2f, railZ, totalLen, 0.18f, 0.18f, IronRailing)
            metal.addBoxCentered(midX, d.ROAD_SURFACE_Y + 0.85f, railZ, totalLen, 0.12f, 0.12f, IronRailing)
        }

        // Crisp road markings
        var mx = xStart + 6f
        while (mx < xEnd - 6f) {
            metal.addBoxCentered(mx, d.ROAD_SURFACE_Y + 0.19f, 0f, 4.6f, 0.04f, 0.22f, LaneMarking)
            mx += 10.5f
        }
        for (side in floatArrayOf(-1f, 1f)) {
            metal.addBoxCentered(midX, d.ROAD_SURFACE_Y + 0.19f, side * (d.ROAD_CARRIAGEWAY_HALF_Z - 0.35f), totalLen - 6f, 0.04f, 0.16f, LaneMarking)
        }

        // Railing posts + warm amber gallery lights + cool-white roadway pole stars (matching Photo 2!)
        var rx = xStart + 4f
        var lampCount = 0
        while (rx < xEnd - 4f) {
            for (side in floatArrayOf(-1f, 1f)) {
                metal.addBoxCentered(rx, d.ROAD_SURFACE_Y + 0.85f, side * (d.SIDEWALK_OUTER_HALF_Z - 0.15f), 0.18f, 1.25f, 0.18f, IronRailing)
                if (lampCount % 2 == 0) {
                    val lz = side * (d.SIDEWALK_OUTER_HALF_Z - 0.28f)
                    lamps.addIcoSphereApprox(rx, d.RAIL_GIRDER_BOTTOM_Y - 1.0f, side * d.RIB_Z_OFFSET, 0.34f, 0.22f, 0.34f, WarmArcadeGlow, 3, 5)
                    if (lampCount % 4 == 0) {
                        val poleTop = d.ROAD_SURFACE_Y + 5.8f
                        metal.addCylinderY(rx, lz, d.ROAD_SURFACE_Y + 0.4f, poleTop, 0.16f, 0.10f, 6, IronRailing)
                        val armEndZ = lz - side * 1.2f
                        metal.addBeam(Vec3(rx, poleTop - 0.2f, lz), Vec3(rx, poleTop + 0.3f, armEndZ), 0.07f, 0.07f, IronRailing)
                        lamps.addIcoSphereApprox(rx, poleTop + 0.15f, armEndZ, 0.38f, 0.32f, 0.38f, CoolLampGlow, 4, 6)
                    }
                }
            }
            rx += 9.5f
            lampCount++
        }
    }

    /**
     * Upper double-track electrified railway deck with authentic SLENDER STEEL T/Y-SHAPED
     * lattice catenary masts (exactly matching real Photos 1, 2 & 3!).
     */
    private fun buildUpperRailwayDeck(concrete: MeshBuilder, ballast: MeshBuilder, metal: MeshBuilder, lamps: MeshBuilder) {
        val d = BridgeDimensions
        val xStart = d.BRIDGE_WEST_END
        val xEnd = d.BRIDGE_EAST_END
        val totalLen = xEnd - xStart
        val midX = (xStart + xEnd) * 0.5f

        val gH = d.RAIL_BED_Y - d.RAIL_GIRDER_BOTTOM_Y
        concrete.addBoxCentered(midX, d.RAIL_GIRDER_BOTTOM_Y + gH * 0.5f, 0f, totalLen, gH, d.RAIL_DECK_HALF_Z * 2f - 0.4f, ConcreteWarmSun, true, 0.48f)

        for (side in floatArrayOf(-1f, 1f)) {
            concrete.addBoxCentered(midX, d.RAIL_BED_Y - 0.35f, side * (d.RAIL_DECK_HALF_Z + 0.2f), totalLen, 0.85f, 0.65f, ConcreteTrim)
            metal.addBoxCentered(midX, d.RAIL_BED_Y + 1.05f, side * (d.RAIL_DECK_HALF_Z + 0.32f), totalLen, 0.16f, 0.14f, IronRailing)
            metal.addBoxCentered(midX, d.RAIL_BED_Y + 0.55f, side * (d.RAIL_DECK_HALF_Z + 0.32f), totalLen, 0.11f, 0.11f, IronRailing)
        }

        // Textured ballast beds + twin steel rail tracks
        for (trackSide in floatArrayOf(-1f, 1f)) {
            val tz = trackSide * d.TRACK_Z_OFFSET
            ballast.addBoxCentered(midX, d.RAIL_BED_Y + 0.2f, tz, totalLen, 0.4f, 3.0f, RailBallast)
            for (railSide in floatArrayOf(-1f, 1f)) {
                metal.addBoxCentered(midX, d.RAIL_BED_Y + 0.52f, tz + railSide * d.TRACK_GAUGE_HALF, totalLen, 0.18f, 0.12f, SteelRail)
            }
        }

        // Authentic slender central Y/T-shaped steel lattice catenary masts (Photos 1 & 3!)
        var px = xStart + 24f
        while (px < xEnd - 18f) {
            val mastTop = d.CATENARY_PORTAL_TOP_Y + 2.6f
            // Tapered central lattice mast between the two tracks
            metal.addBoxCentered(px, (d.RAIL_BED_Y + mastTop) * 0.5f, 0f, 0.34f, mastTop - d.RAIL_BED_Y, 0.34f, SteelDark)
            // Upper wide flared crossbar carrying both track catenaries
            metal.addBeam(Vec3(px, mastTop - 1.2f, 0f), Vec3(px, mastTop - 0.15f, -5.8f), 0.10f, 0.10f, SteelDark)
            metal.addBeam(Vec3(px, mastTop - 1.2f, 0f), Vec3(px, mastTop - 0.15f, 5.8f), 0.10f, 0.10f, SteelDark)
            metal.addBoxCentered(px, mastTop - 1.9f, 0f, 0.20f, 0.20f, 9.2f, SteelDark)
            // Cool-white railway mast lamp (Photo 2!)
            lamps.addIcoSphereApprox(px, mastTop - 0.5f, -3.5f, 0.26f, 0.24f, 0.26f, CoolLampGlow, 3, 5)
            lamps.addIcoSphereApprox(px, mastTop - 0.5f, 3.5f, 0.26f, 0.24f, 0.26f, CoolLampGlow, 3, 5)
            px += 42.0f
        }

        // Fine overhead contact wires
        for (trackSide in floatArrayOf(-1f, 1f)) {
            val tz = trackSide * d.TRACK_Z_OFFSET
            metal.addBoxCentered(midX, d.CATENARY_WIRE_Y, tz, totalLen, 0.08f, 0.08f, SteelDark)
            metal.addBoxCentered(midX, d.CATENARY_WIRE_Y + 1.05f, tz, totalLen, 0.07f, 0.07f, SteelDark)
        }
    }

    private fun buildKhortytsiaCliff(rock: MeshBuilder, grass: MeshBuilder, trees: MeshBuilder) {
        val rng = Random(1952)
        val nx = 22; val nz = 28
        val xMin = -680f; val xMax = -246f
        val zMin = -420f; val zMax = 420f

        val grid = Array(nx) { i ->
            Array(nz) { j ->
                val tx = i.toFloat() / (nx - 1)
                val tz = j.toFloat() / (nz - 1)
                val x = GlMath.lerp(xMin, xMax, tx)
                val z = GlMath.lerp(zMin, zMax, tz)
                val distShore = xMax - x + sin(z * 0.014f) * 26f + cos(z * 0.032f) * 11f
                val steepRise = GlMath.smoothStep(0f, 52f, distShore) * 39f
                val upperTerrace = GlMath.smoothStep(46f, 130f, distShore) * 14f
                val rough = sin(x * 0.055f + z * 0.048f) * 3.2f + cos(x * 0.11f - z * 0.09f) * 1.9f
                var y = -6f + steepRise + upperTerrace + rough * GlMath.smoothStep(0f, 25f, distShore)
                if (abs(z) < 20f && x < -275f) {
                    val flat = 1f - GlMath.smoothStep(10f, 20f, abs(z))
                    y = GlMath.lerp(y, 49.6f, flat * GlMath.smoothStep(-260f, -295f, x))
                }
                if (y > 0f) y *= (1f - 0.35f * GlMath.smoothStep(260f, 420f, abs(z)))
                Vec3(x, y, z)
            }
        }

        for (i in 0 until nx - 1) {
            for (j in 0 until nz - 1) {
                val p00 = grid[i][j]; val p10 = grid[i + 1][j]; val p11 = grid[i + 1][j + 1]; val p01 = grid[i][j + 1]
                val avgY = (p00.y + p10.y + p11.y + p01.y) * 0.25f
                val slope = abs(p10.y - p00.y) + abs(p01.y - p00.y)
                if (avgY < 2.5f || slope > 5.4f || avgY < 22f) {
                    val col = if (avgY < 2.5f) GraniteWet else if ((i + j) % 2 == 0) CliffGraniteA else CliffGraniteB
                    rock.addQuad(p00, p01, p11, p10, col)
                } else {
                    val col = if ((i * 3 + j) % 3 == 0) GrassGolden else GrassPlateau
                    grass.addQuad(p00, p01, p11, p10, col)
                }
            }
        }

        for (b in 0 until 28) {
            val bz = rng.nextFloat() * 340f - 170f
            if (abs(bz) < 15f) continue
            val bx = -256f - rng.nextFloat() * 34f
            val by = 1f + rng.nextFloat() * 8f
            val r = 4.5f + rng.nextFloat() * 8f
            rock.addIcoSphereApprox(bx, by, bz, r * 1.2f, r * 0.78f, r * 1.1f, if (b % 2 == 0) CliffGraniteA else CliffGraniteB, 4, 6)
        }

        for (t in 0 until 90) {
            val tz = rng.nextFloat() * 440f - 220f
            val tx = -298f - rng.nextFloat() * 250f
            if (abs(tz) < 20f) continue
            val distShore = -246f - tx + sin(tz * 0.014f) * 26f + cos(tz * 0.032f) * 11f
            val yBase = -6f + GlMath.smoothStep(0f, 52f, distShore) * 39f + GlMath.smoothStep(46f, 130f, distShore) * 14f
            if (yBase < 24f) continue
            val groundY = yBase * (1f - 0.35f * GlMath.smoothStep(260f, 420f, abs(tz))) - 1.2f
            if (t % 3 != 0) addPineTree(trees, tx, groundY, tz, 9f + rng.nextFloat() * 7f, rng.nextBoolean())
            else addOakTree(trees, tx, groundY, tz, 7.5f + rng.nextFloat() * 5.5f)
        }
    }

    private fun buildLeftBankEmbankment(rock: MeshBuilder, grass: MeshBuilder, trees: MeshBuilder) {
        val rng = Random(1984)
        val nx = 20; val nz = 26
        val xMin = 248f; val xMax = 680f
        val zMin = -420f; val zMax = 420f

        val grid = Array(nx) { i ->
            Array(nz) { j ->
                val tx = i.toFloat() / (nx - 1); val tz = j.toFloat() / (nz - 1)
                val x = GlMath.lerp(xMin, xMax, tx); val z = GlMath.lerp(zMin, zMax, tz)
                val distShore = x - xMin + sin(z * 0.012f) * 22f
                val rise = GlMath.smoothStep(0f, 68f, distShore) * 34f + GlMath.smoothStep(65f, 190f, distShore) * 16f
                val undul = sin(x * 0.04f) * cos(z * 0.035f) * 2.5f
                var y = -6f + rise + undul * GlMath.smoothStep(0f, 40f, distShore)
                if (abs(z) < 20f && x > 275f) {
                    val flat = 1f - GlMath.smoothStep(10f, 20f, abs(z))
                    y = GlMath.lerp(y, 49.0f, flat * GlMath.smoothStep(260f, 295f, x))
                }
                if (y > 0f) y *= (1f - 0.35f * GlMath.smoothStep(260f, 420f, abs(z)))
                Vec3(x, y, z)
            }
        }

        for (i in 0 until nx - 1) {
            for (j in 0 until nz - 1) {
                val p00 = grid[i][j]; val p10 = grid[i + 1][j]; val p11 = grid[i + 1][j + 1]; val p01 = grid[i][j + 1]
                val avgY = (p00.y + p10.y + p11.y + p01.y) * 0.25f
                if (avgY < 9.5f) {
                    rock.addQuad(p00, p01, p11, p10, if (avgY < 2.0f) GraniteWet else CliffGraniteB)
                } else {
                    grass.addQuad(p00, p01, p11, p10, if ((i + j) % 3 == 0) GrassGolden else GrassPlateau)
                }
            }
        }

        for (t in 0 until 65) {
            val tz = rng.nextFloat() * 420f - 210f
            val tx = 300f + rng.nextFloat() * 240f
            if (abs(tz) < 22f) continue
            val distShore = tx - 248f + sin(tz * 0.012f) * 22f
            val yBase = -6f + GlMath.smoothStep(0f, 68f, distShore) * 34f + GlMath.smoothStep(65f, 190f, distShore) * 16f
            if (yBase < 14f) continue
            val groundY = yBase * (1f - 0.35f * GlMath.smoothStep(260f, 420f, abs(tz))) - 1.0f
            if (t % 2 == 0) addOakTree(trees, tx, groundY, tz, 7.5f + rng.nextFloat() * 5.5f)
            else addPineTree(trees, tx, groundY, tz, 8.5f + rng.nextFloat() * 6f, false)
        }
    }

    private fun buildDistantSkyline(skyline: MeshBuilder) {
        val rng = Random(2026)
        for (i in 0 until 26) {
            val bx = 445f + rng.nextFloat() * 195f
            val bz = rng.nextFloat() * 460f - 230f
            if (abs(bz) < 28f) continue
            val bw = 14f + rng.nextFloat() * 20f
            val bd = 12f + rng.nextFloat() * 16f
            val bh = 18f + rng.nextFloat() * 42f
            skyline.addBoxCentered(bx, 40f + bh * 0.5f, bz, bw, bh, bd, DistantCity)
            if (i % 2 == 0) {
                for (w in 0 until 3) {
                    val wy = 48f + rng.nextFloat() * (bh - 12f)
                    val wz = bz + (rng.nextFloat() - 0.5f) * (bd * 0.65f)
                    skyline.addBoxCentered(bx - bw * 0.5f - 0.15f, wy, wz, 0.25f, 1.5f, 1.8f, DistantWindow)
                }
            }
        }

        // Iconic distant Zaporizhzhia New Bridge H-pylon tower silhouette downstream (Photos 2 & 3!)
        val pyX = 24f
        val pyZ = -385f
        val pylonConcrete = MatColor(0.56f, 0.58f, 0.62f, roughness = 0.85f, matType = 0f)
        val aviationRed = MatColor(1.0f, 0.18f, 0.16f, roughness = 0.1f, emissive = 1.0f, matType = 4f)
        skyline.addBoxCentered(pyX - 11f, 72f, pyZ, 4.6f, 144f, 5.4f, pylonConcrete)
        skyline.addBoxCentered(pyX + 11f, 72f, pyZ, 4.6f, 144f, 5.4f, pylonConcrete)
        skyline.addBoxCentered(pyX, 48f, pyZ, 26f, 4.2f, 5.0f, pylonConcrete)
        skyline.addBoxCentered(pyX, 118f, pyZ, 24f, 3.6f, 4.6f, pylonConcrete)
        skyline.addBoxCentered(pyX, 138f, pyZ, 23f, 3.2f, 4.2f, pylonConcrete)
        skyline.addIcoSphereApprox(pyX - 11f, 146f, pyZ, 1.1f, 1.1f, 1.1f, aviationRed, 3, 5)
        skyline.addIcoSphereApprox(pyX + 11f, 146f, pyZ, 1.1f, 1.1f, 1.1f, aviationRed, 3, 5)
        // Secondary low river support piers in the distance
        for (px in floatArrayOf(-128f, -92f, 96f, 134f)) {
            skyline.addBoxCentered(px, 16f, pyZ - 12f, 4.2f, 32f, 4.8f, pylonConcrete)
        }
    }

    private fun addPineTree(mb: MeshBuilder, x: Float, y: Float, z: Float, height: Float, dark: Boolean) {
        val col = if (dark) PineDark else PineMid
        mb.addCylinderY(x, z, y, y + height * 0.35f, 0.55f, 0.38f, 5, TreeTrunk)
        mb.addCone(x, y + height * 0.26f, z, height * 0.48f, height * 0.34f, 6, col)
        mb.addCone(x, y + height * 0.52f, z, height * 0.42f, height * 0.25f, 6, col)
        mb.addCone(x, y + height * 0.74f, z, height * 0.32f, height * 0.16f, 6, col)
    }

    private fun addOakTree(mb: MeshBuilder, x: Float, y: Float, z: Float, height: Float) {
        mb.addCylinderY(x, z, y, y + height * 0.46f, 0.52f, 0.34f, 5, TreeTrunk)
        mb.addIcoSphereApprox(x, y + height * 0.68f, z, height * 0.42f, height * 0.34f, height * 0.40f, OakGreen, 4, 6)
    }

    private fun buildWaterGrid(): SimplePosMesh {
        val steps = 68; val extent = 1250f
        val verts = FloatArray((steps - 1) * (steps - 1) * 6 * 3)
        var k = 0
        fun mapCoord(i: Int): Float {
            val t = (i.toFloat() / (steps - 1)) * 2f - 1f
            return (if (t < 0f) -1f else 1f) * (0.28f * abs(t) + 0.72f * t * t) * extent
        }
        for (i in 0 until steps - 1) {
            val x0 = mapCoord(i); val x1 = mapCoord(i + 1)
            for (j in 0 until steps - 1) {
                val z0 = mapCoord(j); val z1 = mapCoord(j + 1)
                verts[k++] = x0; verts[k++] = 0f; verts[k++] = z0
                verts[k++] = x0; verts[k++] = 0f; verts[k++] = z1
                verts[k++] = x1; verts[k++] = 0f; verts[k++] = z1
                verts[k++] = x0; verts[k++] = 0f; verts[k++] = z0
                verts[k++] = x1; verts[k++] = 0f; verts[k++] = z1
                verts[k++] = x1; verts[k++] = 0f; verts[k++] = z0
            }
        }
        return uploadSimplePosMesh(verts)
    }

    private fun buildSkyDome(): SimplePosMesh {
        val latSteps = 18; val lonSteps = 32; val radius = 1750f
        val verts = FloatArray(latSteps * lonSteps * 6 * 3)
        var k = 0
        for (i in 0 until latSteps) {
            val t0 = -Math.PI.toFloat() * 0.2f + Math.PI.toFloat() * 0.7f * i / latSteps
            val t1 = -Math.PI.toFloat() * 0.2f + Math.PI.toFloat() * 0.7f * (i + 1) / latSteps
            for (j in 0 until lonSteps) {
                val p0 = Math.PI.toFloat() * 2f * j / lonSteps
                val p1 = Math.PI.toFloat() * 2f * (j + 1) / lonSteps
                val v00 = Vec3(radius * cos(t0) * cos(p0), radius * sin(t0), radius * cos(t0) * sin(p0))
                val v01 = Vec3(radius * cos(t0) * cos(p1), radius * sin(t0), radius * cos(t0) * sin(p1))
                val v11 = Vec3(radius * cos(t1) * cos(p1), radius * sin(t1), radius * cos(t1) * sin(p1))
                val v10 = Vec3(radius * cos(t1) * cos(p0), radius * sin(t1), radius * cos(t1) * sin(p0))
                verts[k++] = v00.x; verts[k++] = v00.y; verts[k++] = v00.z
                verts[k++] = v11.x; verts[k++] = v11.y; verts[k++] = v11.z
                verts[k++] = v01.x; verts[k++] = v01.y; verts[k++] = v01.z
                verts[k++] = v00.x; verts[k++] = v00.y; verts[k++] = v00.z
                verts[k++] = v10.x; verts[k++] = v10.y; verts[k++] = v10.z
                verts[k++] = v11.x; verts[k++] = v11.y; verts[k++] = v11.z
            }
        }
        return uploadSimplePosMesh(verts)
    }

    private fun uploadSimplePosMesh(verts: FloatArray): SimplePosMesh {
        val buf = java.nio.ByteBuffer.allocateDirect(verts.size * 4)
            .order(java.nio.ByteOrder.nativeOrder()).asFloatBuffer()
        buf.put(verts); buf.position(0)
        val vbo = IntArray(1)
        android.opengl.GLES20.glGenBuffers(1, vbo, 0)
        android.opengl.GLES20.glBindBuffer(android.opengl.GLES20.GL_ARRAY_BUFFER, vbo[0])
        android.opengl.GLES20.glBufferData(android.opengl.GLES20.GL_ARRAY_BUFFER, verts.size * 4, buf, android.opengl.GLES20.GL_STATIC_DRAW)
        android.opengl.GLES20.glBindBuffer(android.opengl.GLES20.GL_ARRAY_BUFFER, 0)
        return SimplePosMesh(verts.size / 3, vbo[0])
    }
}
