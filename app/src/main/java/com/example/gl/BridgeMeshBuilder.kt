package com.example.gl

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Procedurally constructs the entire monumental architectural scene of the
 * Preobrazhensky Bridge over the New Dnieper:
 *  - 4 twin-rib parabolic reinforced-concrete arches with cross-diaphragms
 *  - 5 massive granite-clad river piers with pointed hydrodynamic cutwaters & portals
 *  - Open-spandrel double-tier columns & arched cross-lintels
 *  - Lower highway deck (asphalt, lane markings, cantilevered sidewalks, balustrades, street lamps)
 *  - Upper double-track railway deck (box-girder arches, ballast, sleepers, steel rails, catenary portals & wires)
 *  - West & East approach viaduct arches & abutments
 *  - Khortytsia Island granite cliffs, rolling pine/oak plateaus, left bank embankment & distant skyline
 */
object BridgeMeshBuilder {

    // Architectural palette (calibrated for golden-hour & crisp daylight)
    private val ConcreteLight = MatColor(0.84f, 0.82f, 0.77f, roughness = 0.82f, stress = 0.45f, matType = 0f)
    private val ConcreteWarm = MatColor(0.76f, 0.73f, 0.67f, roughness = 0.86f, stress = 0.55f, matType = 0f)
    private val ConcreteArchRib = MatColor(0.87f, 0.84f, 0.78f, roughness = 0.78f, stress = 0.75f, matType = 0f)
    private val ConcreteTrim = MatColor(0.90f, 0.88f, 0.83f, roughness = 0.72f, stress = 0.35f, matType = 0f)
    private val ConcreteDark = MatColor(0.55f, 0.54f, 0.52f, roughness = 0.90f, stress = 0.50f, matType = 0f)
    private val GranitePier = MatColor(0.50f, 0.48f, 0.46f, roughness = 0.88f, stress = 0.92f, matType = 1f)
    private val GraniteWet = MatColor(0.32f, 0.33f, 0.34f, roughness = 0.52f, stress = 0.96f, matType = 1f)
    private val Asphalt = MatColor(0.20f, 0.21f, 0.23f, roughness = 0.88f, stress = 0.38f, matType = 3f)
    private val LaneMarking = MatColor(0.92f, 0.90f, 0.82f, roughness = 0.65f, stress = 0.0f, matType = 3f)
    private val SidewalkSlab = MatColor(0.72f, 0.70f, 0.66f, roughness = 0.84f, stress = 0.32f, matType = 0f)
    private val RailBallast = MatColor(0.42f, 0.39f, 0.36f, roughness = 0.95f, stress = 0.42f, matType = 1f)
    private val SteelDark = MatColor(0.24f, 0.28f, 0.32f, roughness = 0.38f, stress = 0.30f, matType = 3f)
    private val SteelRail = MatColor(0.68f, 0.72f, 0.76f, roughness = 0.22f, stress = 0.0f, matType = 3f)
    private val IronRailing = MatColor(0.18f, 0.22f, 0.25f, roughness = 0.45f, stress = 0.0f, matType = 3f)
    private val LampGlow = MatColor(1.00f, 0.82f, 0.46f, roughness = 0.20f, emissive = 1.0f, stress = 0.0f, matType = 4f)
    private val BeaconRed = MatColor(1.00f, 0.26f, 0.20f, roughness = 0.20f, emissive = 1.0f, stress = 0.0f, matType = 4f)

    // Terrain palette (Khortytsia granite + steppe pines)
    private val CliffGraniteA = MatColor(0.46f, 0.43f, 0.39f, roughness = 0.92f, stress = 0f, matType = 1f)
    private val CliffGraniteB = MatColor(0.38f, 0.36f, 0.33f, roughness = 0.94f, stress = 0f, matType = 1f)
    private val GrassPlateau = MatColor(0.27f, 0.40f, 0.22f, roughness = 0.95f, stress = 0f, matType = 2f)
    private val GrassDry = MatColor(0.36f, 0.44f, 0.24f, roughness = 0.95f, stress = 0f, matType = 2f)
    private val PineDark = MatColor(0.14f, 0.27f, 0.16f, roughness = 0.92f, stress = 0f, matType = 2f)
    private val PineMid = MatColor(0.19f, 0.34f, 0.19f, roughness = 0.90f, stress = 0f, matType = 2f)
    private val OakGreen = MatColor(0.24f, 0.39f, 0.18f, roughness = 0.90f, stress = 0f, matType = 2f)
    private val TreeTrunk = MatColor(0.30f, 0.21f, 0.14f, roughness = 0.95f, stress = 0f, matType = 1f)
    private val DistantCity = MatColor(0.46f, 0.49f, 0.54f, roughness = 0.85f, stress = 0f, matType = 0f)
    private val DistantWindow = MatColor(1.0f, 0.84f, 0.55f, roughness = 0.3f, emissive = 0.95f, stress = 0f, matType = 4f)

    data class SceneMeshes(
        val bridgeCore: GlMesh,
        val bridgeWireframe: GlLineMesh,
        val decksAndRailings: GlMesh,
        val lampsAndBeacons: GlMesh,
        val terrain: GlMesh,
        val trees: GlMesh,
        val skyline: GlMesh,
        val waterGrid: SimplePosMesh,
        val skyDome: SimplePosMesh,
        val stressArrows: GlLineMesh,
    ) {
        fun releaseAll() {
            bridgeCore.release()
            bridgeWireframe.release()
            decksAndRailings.release()
            lampsAndBeacons.release()
            terrain.release()
            trees.release()
            skyline.release()
            waterGrid.release()
            skyDome.release()
            stressArrows.release()
        }
    }

    fun buildAll(): SceneMeshes {
        val core = MeshBuilder(120_000).apply { enableWireframeCapture(60_000) }
        val decks = MeshBuilder(80_000)
        val lamps = MeshBuilder(16_000)
        val terrain = MeshBuilder(60_000)
        val trees = MeshBuilder(40_000)
        val skyline = MeshBuilder(16_000)
        val arrows = MeshBuilder(8_000).apply { enableWireframeCapture(16_000) }

        buildPiers(core, lamps)
        buildFourArchesAndSpandrels(core, arrows)
        buildApproachViaducts(core)
        buildLowerRoadDeck(decks, lamps)
        buildUpperRailwayDeck(decks, lamps)
        buildKhortytsiaCliff(terrain, trees)
        buildLeftBankEmbankment(terrain, trees)
        buildDistantSkyline(skyline)

        return SceneMeshes(
            bridgeCore = core.uploadToGpu(),
            bridgeWireframe = core.uploadWireframeToGpu(),
            decksAndRailings = decks.uploadToGpu(),
            lampsAndBeacons = lamps.uploadToGpu(),
            terrain = terrain.uploadToGpu(),
            trees = trees.uploadToGpu(),
            skyline = skyline.uploadToGpu(),
            waterGrid = buildWaterGrid(),
            skyDome = buildSkyDome(),
            stressArrows = arrows.uploadWireframeToGpu(),
        )
    }

    private fun buildPiers(mb: MeshBuilder, lamps: MeshBuilder) {
        val d = BridgeDimensions
        for ((idx, px) in d.PIER_XS.withIndex()) {
            val isShore = (idx == 0 || idx == d.PIER_XS.lastIndex)
            val baseHalfX = if (isShore) d.PIER_BASE_HALF_X + 2.8f else d.PIER_BASE_HALF_X
            val shaftHalfX = if (isShore) d.PIER_HALF_X + 2.1f else d.PIER_HALF_X

            // 1. Submerged granite footing & waterline cutwater plinth
            mb.addBoxCentered(px, -4.5f, 0f, baseHalfX * 2.15f, 16.0f, d.PIER_HALF_Z * 2.1f, GraniteWet, false, 0.96f)

            // Hydrodynamic triangular icebreakers (cutwaters) upstream (-Z) and downstream (+Z)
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
                    mb.addQuad(bL, bT, tT, tL, GranitePier, 0.9f, 0.95f, 0.85f, 0.85f)
                    mb.addQuad(bT, bR, tR, tT, GranitePier, 0.95f, 0.9f, 0.85f, 0.85f)
                    mb.addTri(tL, tT, tSlope, ConcreteWarm)
                    mb.addTri(tT, tR, tSlope, ConcreteWarm)
                } else {
                    mb.addQuad(bT, bL, tL, tT, GranitePier, 0.95f, 0.9f, 0.85f, 0.85f)
                    mb.addQuad(bR, bT, tT, tR, GranitePier, 0.9f, 0.95f, 0.85f, 0.85f)
                    mb.addTri(tT, tL, tSlope, ConcreteWarm)
                    mb.addTri(tR, tT, tSlope, ConcreteWarm)
                }
            }

            // 2. Stepped rusticated stone belt right above cutwater (Y = 3.5..6.8)
            mb.addBoxCentered(px, 5.15f, 0f, baseHalfX * 2.02f, 3.3f, d.PIER_HALF_Z * 2.06f, GranitePier, true, 0.93f)
            mb.addBoxCentered(px, 6.85f, 0f, baseHalfX * 2.12f, 0.95f, d.PIER_HALF_Z * 2.16f, ConcreteTrim, false, 0.72f)

            // 3. Main monumental twin-shaft concrete pier rising from springing to lower deck
            mb.addBoxCentered(px, 21.8f, 0f, shaftHalfX * 2f, 29.8f, d.PIER_HALF_Z * 1.96f, ConcreteWarm, true, 0.82f)

            // Architectural recessed shadow bands / vertical pilasters on both ±Z pier faces
            for (zSide in floatArrayOf(-1f, 1f)) {
                val faceZ = zSide * (d.PIER_HALF_Z * 0.98f + 0.55f)
                // Twin monumental pilasters framing each pier face
                mb.addBoxCentered(px - shaftHalfX * 0.62f, 21.8f, faceZ, shaftHalfX * 0.66f, 29.8f, 1.3f, ConcreteLight, true, 0.68f)
                mb.addBoxCentered(px + shaftHalfX * 0.62f, 21.8f, faceZ, shaftHalfX * 0.66f, 29.8f, 1.3f, ConcreteLight, true, 0.68f)
                // Upper pilasters rising flanking the road deck up to railway level
                mb.addBoxCentered(px - shaftHalfX * 0.58f, 44.6f, faceZ, shaftHalfX * 0.58f, 13.0f, 1.15f, ConcreteLight, true, 0.55f)
                mb.addBoxCentered(px + shaftHalfX * 0.58f, 44.6f, faceZ, shaftHalfX * 0.58f, 13.0f, 1.15f, ConcreteLight, true, 0.55f)
                // Classic Stalinist-neoclassical cornice brackets under railway & road decks
                mb.addBoxCentered(px, 36.6f, zSide * (d.PIER_HALF_Z + 0.7f), shaftHalfX * 2.25f, 1.65f, 1.9f, ConcreteTrim, false, 0.50f)
                mb.addBoxCentered(px, 49.0f, zSide * (d.PIER_HALF_Z + 0.5f), shaftHalfX * 2.20f, 1.8f, 1.7f, ConcreteTrim, false, 0.45f)
                // Monumental stepped pinnacle cap slightly proud of railway parapet
                mb.addBoxCentered(px, 51.8f, zSide * (d.PIER_HALF_Z + 0.35f), shaftHalfX * 1.9f, 1.9f, 1.6f, ConcreteTrim, false, 0.25f)

                // Navigation warning red beacon on each river pier cutwater nose!
                if (!isShore) {
                    lamps.addCylinderY(px, zSide * (cwTipZ - 1.6f), cwTop, cwTop + 2.0f, 0.16f, 0.12f, 6, SteelDark)
                    lamps.addIcoSphereApprox(px, cwTop + 2.35f, zSide * (cwTipZ - 1.6f), 0.48f, 0.48f, 0.48f, BeaconRed, 4, 6)
                }
            }

            // Solid cross-wall cap under upper railway deck at pier (leaving road portal clear visually on flanks)
            mb.addBoxCentered(px, 44.6f, -d.PIER_HALF_Z * 0.86f, shaftHalfX * 1.95f, 12.6f, 1.8f, ConcreteWarm, false, 0.52f)
            mb.addBoxCentered(px, 44.6f, d.PIER_HALF_Z * 0.86f, shaftHalfX * 1.95f, 12.6f, 1.8f, ConcreteWarm, false, 0.52f)
            mb.addBoxCentered(px, 47.4f, 0f, shaftHalfX * 2.0f, 3.2f, d.PIER_HALF_Z * 1.85f, ConcreteLight, true, 0.48f)

            // Twin shore abutment decorative obelisk pedestals
            if (isShore) {
                for (zSide in floatArrayOf(-1f, 1f)) {
                    val obZ = zSide * (d.PIER_HALF_Z + 1.0f)
                    mb.addBoxCentered(px, 54.4f, obZ, 3.2f, 4.6f, 2.4f, ConcreteTrim, true, 0.22f)
                    mb.addBoxCentered(px, 57.1f, obZ, 2.2f, 1.4f, 1.7f, ConcreteLight, false, 0.20f)
                    lamps.addIcoSphereApprox(px, 58.2f, obZ, 0.55f, 0.55f, 0.55f, LampGlow, 4, 6)
                }
            }
        }
    }

    private fun buildFourArchesAndSpandrels(mb: MeshBuilder, arrows: MeshBuilder) {
        val d = BridgeDimensions
        val ribSegments = 30
        val halfSpan = d.ARCH_HALF_SPAN_CLEAR
        val halfRibZ = d.RIB_WIDTH_Z * 0.5f

        for (spanIdx in 0 until d.ARCH_COUNT) {
            val centerX = (d.PIER_XS[spanIdx] + d.PIER_XS[spanIdx + 1]) * 0.5f

            // Build twin parallel parabolic reinforced-concrete arch ribs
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

                    // Outer chamfered rib edges (+Z and -Z)
                    val p0iO = Vec3(x0, yIn0, zOut)
                    val p1iO = Vec3(x1, yIn1, zOut)
                    val p1oO = Vec3(x1, yOut1, zOut)
                    val p0oO = Vec3(x0, yOut0, zOut)

                    val p0iI = Vec3(x0, yIn0, zIn)
                    val p1iI = Vec3(x1, yIn1, zIn)
                    val p1oI = Vec3(x1, yOut1, zIn)
                    val p0oI = Vec3(x0, yOut0, zIn)

                    // +Z side
                    mb.addQuad(p0iO, p1iO, p1oO, p0oO, ConcreteArchRib, s0, s1, s1, s0, true)
                    // -Z side
                    mb.addQuad(p1iI, p0iI, p0oI, p1oI, ConcreteArchRib, s1, s0, s0, s1, true)
                    // Top extrados
                    mb.addQuad(p0oO, p1oO, p1oI, p0oI, ConcreteTrim, s0, s1, s1, s0, false)
                    // Bottom intrados (darker shaded underside gives huge architectural depth!)
                    mb.addQuad(p1iO, p0iO, p0iI, p1iI, ConcreteDark, s1, s0, s0, s1, false)
                }
            }

            // Transverse cross-bracing diaphragms connecting the twin arch ribs
            val crossCount = 9
            for (k in 1 until crossCount) {
                val u = -0.86f + 1.72f * (k.toFloat() / crossCount)
                val cx = centerX + u * halfSpan
                val cy = d.archCenterY(u)
                val thick = d.archThickness(u) * 0.62f
                mb.addBoxCentered(cx, cy, 0f, 1.35f, thick, d.RIB_Z_OFFSET * 2f - d.RIB_WIDTH_Z + 0.4f, ConcreteWarm, false, d.archStressFactor(u) * 0.72f)
            }

            // Animated force-flow vectors along the parabolic arch ribs pointing compression into the piers!
            for (ribSide in floatArrayOf(-1f, 1f)) {
                val zLine = ribSide * (d.RIB_Z_OFFSET + halfRibZ + 0.65f)
                for (step in 0 until 8) {
                    val sideSign = if (step < 4) -1f else 1f
                    val idx = if (step < 4) step else step - 4
                    val uStart = sideSign * (0.14f + idx * 0.21f)
                    val uEnd = sideSign * (0.14f + idx * 0.21f + 0.14f)
                    val x0 = centerX + uStart * halfSpan
                    val y0 = d.archCenterY(uStart)
                    val x1 = centerX + uEnd * halfSpan
                    val y1 = d.archCenterY(uEnd)
                    val stress = d.archStressFactor(uEnd)
                    val r = GlMath.lerp(0.25f, 1.0f, stress)
                    val g = GlMath.lerp(0.88f, 0.35f, stress)
                    val b = GlMath.lerp(0.98f, 0.16f, stress)
                    arrows.addLineSegment(x0, y0, zLine, x1, y1, zLine, r, g, b, 1f)
                    // Arrowhead
                    val dx = x1 - x0; val dy = y1 - y0
                    val len = kotlin.math.sqrt(dx * dx + dy * dy).coerceAtLeast(0.01f)
                    val ux = dx / len; val uy = dy / len
                    val nx = -uy; val ny = ux
                    arrows.addLineSegment(x1, y1, zLine, x1 - ux * 2.2f + nx * 1.1f, y1 - uy * 2.2f + ny * 1.1f, zLine, r, g, b, 1f)
                    arrows.addLineSegment(x1, y1, zLine, x1 - ux * 2.2f - nx * 1.1f, y1 - uy * 2.2f - ny * 1.1f, zLine, r, g, b, 1f)
                }
            }

            // Open-spandrel vertical columns (both tiers: arch -> road deck, road deck -> railway deck)
            val colBays = 10
            for (cIdx in 1 until colBays) {
                val u = -1f + 2f * cIdx / colBays
                val x = centerX + u * halfSpan
                val archTopY = d.archExtradosY(u)
                val colW = 1.55f
                val colZ = 1.85f

                for (zSide in floatArrayOf(-1f, 1f)) {
                    val cz = zSide * d.RIB_Z_OFFSET
                    // Lower spandrel column from arch rib extrados up to lower road girder
                    val lowerH = d.ROAD_GIRDER_BOTTOM_Y - archTopY + 0.5f
                    if (lowerH > 0.6f) {
                        val cy = archTopY + lowerH * 0.5f - 0.25f
                        mb.addBoxCentered(x, cy, cz, colW, lowerH, colZ, ConcreteLight, true, d.archStressFactor(u) * 0.65f)
                        // Small flared capital under lower girder
                        mb.addBoxCentered(x, d.ROAD_GIRDER_BOTTOM_Y - 0.45f, cz, colW * 1.48f, 0.9f, colZ * 1.25f, ConcreteTrim, false, 0.48f)
                    }

                    // Upper-tier portal column rising cleanly from road deck edge up to upper railway girder
                    val upperH = d.RAIL_GIRDER_BOTTOM_Y - d.ROAD_SURFACE_Y + 0.8f
                    val upperY = d.ROAD_SURFACE_Y + upperH * 0.5f - 0.2f
                    mb.addBoxCentered(x, upperY, cz, colW * 1.08f, upperH, colZ * 1.05f, ConcreteLight, true, 0.58f)
                    // Flared capital under railway deck girder
                    mb.addBoxCentered(x, d.RAIL_GIRDER_BOTTOM_Y - 0.55f, cz, colW * 1.65f, 1.1f, colZ * 1.28f, ConcreteTrim, false, 0.50f)
                }

                // Cross-beam under lower deck girder connecting the twin columns (when tall enough)
                if (d.ROAD_GIRDER_BOTTOM_Y - archTopY > 7.0f) {
                    mb.addBoxCentered(x, (archTopY + d.ROAD_GIRDER_BOTTOM_Y) * 0.5f, 0f, 1.05f, 1.2f, d.RIB_Z_OFFSET * 2f - 1.0f, ConcreteWarm, false, 0.42f)
                }

                // Subtle vertical load arrow from railway deck down to arch rib
                if (cIdx % 2 == 0) {
                    arrows.addLineSegment(x, d.RAIL_GIRDER_BOTTOM_Y - 0.5f, d.RIB_Z_OFFSET + 1.4f, x, archTopY + 0.8f, d.RIB_Z_OFFSET + 1.4f, 0.35f, 0.82f, 1.0f, 0.85f)
                }
            }

            // Iconic subtle arched longitudinal fascia lintels between upper-tier columns (giving Preobrazhensky's airy arcade silhouette!)
            val bayStep = (halfSpan * 2f) / colBays
            for (cIdx in 0 until colBays) {
                val bx0 = centerX - halfSpan + cIdx * bayStep
                val bx1 = bx0 + bayStep
                val midX = (bx0 + bx1) * 0.5f
                val subSteps = 6
                for (zSide in floatArrayOf(-1f, 1f)) {
                    val cz = zSide * d.RIB_Z_OFFSET
                    for (s in 0 until subSteps) {
                        val t0 = -1f + 2f * s / subSteps
                        val t1 = -1f + 2f * (s + 1) / subSteps
                        val x0 = midX + t0 * (bayStep * 0.5f - 0.7f)
                        val x1 = midX + t1 * (bayStep * 0.5f - 0.7f)
                        val archDrop0 = 2.1f * t0 * t0 + 0.35f
                        val archDrop1 = 2.1f * t1 * t1 + 0.35f
                        val yTop = d.RAIL_GIRDER_BOTTOM_Y + 0.1f
                        val yBot0 = d.RAIL_GIRDER_BOTTOM_Y - archDrop0
                        val yBot1 = d.RAIL_GIRDER_BOTTOM_Y - archDrop1
                        val zF = cz + 0.9f
                        val zB = cz - 0.9f
                        mb.addQuad(Vec3(x0, yBot0, zF), Vec3(x1, yBot1, zF), Vec3(x1, yTop, zF), Vec3(x0, yTop, zF), ConcreteLight)
                        mb.addQuad(Vec3(x1, yBot1, zB), Vec3(x0, yBot0, zB), Vec3(x0, yTop, zB), Vec3(x1, yTop, zB), ConcreteLight)
                        mb.addQuad(Vec3(x1, yBot1, zF), Vec3(x0, yBot0, zF), Vec3(x0, yBot0, zB), Vec3(x1, yBot1, zB), ConcreteDark)
                    }
                }
            }
        }
    }

    private fun buildApproachViaducts(mb: MeshBuilder) {
        val d = BridgeDimensions
        for (side in floatArrayOf(-1f, 1f)) {
            val startX = side * 232f
            for (v in 0 until d.APPROACH_COUNT_PER_SIDE) {
                val xA = startX + side * (v * d.APPROACH_SPAN + 6f)
                val xB = startX + side * ((v + 1) * d.APPROACH_SPAN + 6f)
                val minX = minOf(xA, xB)
                val maxX = maxOf(xA, xB)
                val midX = (minX + maxX) * 0.5f
                val halfW = (maxX - minX) * 0.5f - 2.6f

                // Viaduct intermediate pier into bank slope
                mb.addBoxCentered(xB, 22.0f, 0f, 5.2f, 44.0f, d.PIER_HALF_Z * 1.92f, ConcreteWarm, true, 0.72f)
                mb.addBoxCentered(xB, 44.6f, -d.PIER_HALF_Z * 0.85f, 4.6f, 12.6f, 1.8f, ConcreteLight)
                mb.addBoxCentered(xB, 44.6f, d.PIER_HALF_Z * 0.85f, 4.6f, 12.6f, 1.8f, ConcreteLight)

                // Semicircular concrete viaduct arch supporting lower deck
                val segs = 12
                val archR = halfW * 0.96f
                val springY = 23.0f
                for (s in 0 until segs) {
                    val a0 = Math.PI.toFloat() * s / segs
                    val a1 = Math.PI.toFloat() * (s + 1) / segs
                    val px0 = midX - cos(a0) * archR
                    val px1 = midX - cos(a1) * archR
                    val py0 = springY + sin(a0) * 11.2f
                    val py1 = springY + sin(a1) * 11.2f
                    val yTop = d.ROAD_GIRDER_BOTTOM_Y + 0.2f
                    val zF = d.PIER_HALF_Z * 0.9f
                    val zB = -zF
                    mb.addQuad(Vec3(px0, py0, zF), Vec3(px1, py1, zF), Vec3(px1, yTop, zF), Vec3(px0, yTop, zF), ConcreteWarm)
                    mb.addQuad(Vec3(px1, py1, zB), Vec3(px0, py0, zB), Vec3(px0, yTop, zB), Vec3(px1, yTop, zB), ConcreteWarm)
                    mb.addQuad(Vec3(px1, py1, zF), Vec3(px0, py0, zF), Vec3(px0, py0, zB), Vec3(px1, py1, zB), ConcreteDark)
                }

                // Upper viaduct arcade wall columns
                for (k in 0..2) {
                    val ux = minX + (maxX - minX) * (k / 2f)
                    for (zs in floatArrayOf(-1f, 1f)) {
                        mb.addBoxCentered(ux, 43.2f, zs * d.RIB_Z_OFFSET, 1.8f, 10.6f, 2.0f, ConcreteLight, false, 0.45f)
                    }
                }
            }
            // Heavy stone embankment abutment portal
            val abX = side * (232f + d.APPROACH_COUNT_PER_SIDE * d.APPROACH_SPAN + 12f)
            mb.addBoxCentered(abX, 26.0f, 0f, 16.0f, 52.0f, 18.0f, ConcreteWarm, true, 0.65f)
            mb.addBoxCentered(abX, 52.2f, 0f, 16.8f, 2.2f, 18.8f, ConcreteTrim)
        }
    }

    private fun buildLowerRoadDeck(mb: MeshBuilder, lamps: MeshBuilder) {
        val d = BridgeDimensions
        val xStart = d.BRIDGE_WEST_END
        val xEnd = d.BRIDGE_EAST_END
        val totalLen = xEnd - xStart
        val midX = (xStart + xEnd) * 0.5f

        // Structural concrete deck girder slab
        mb.addBoxCentered(midX, (d.ROAD_GIRDER_BOTTOM_Y + d.ROAD_SURFACE_Y) * 0.5f - 0.1f, 0f, totalLen, 2.0f, d.SIDEWALK_OUTER_HALF_Z * 2f - 0.6f, ConcreteWarm, true, 0.42f)

        // Asphalt carriageway surface (8.4 m wide)
        mb.addBoxCentered(midX, d.ROAD_SURFACE_Y + 0.08f, 0f, totalLen, 0.16f, d.ROAD_CARRIAGEWAY_HALF_Z * 2f, Asphalt)

        // Cantilevered pedestrian sidewalks & fascia curb trims
        for (side in floatArrayOf(-1f, 1f)) {
            val swInner = d.ROAD_CARRIAGEWAY_HALF_Z
            val swOuter = d.SIDEWALK_OUTER_HALF_Z
            val swCenterZ = side * (swInner + swOuter) * 0.5f
            val swW = swOuter - swInner
            mb.addBoxCentered(midX, d.ROAD_SURFACE_Y + 0.22f, swCenterZ, totalLen, 0.44f, swW, SidewalkSlab)
            // Outer molded concrete fascia cornice
            mb.addBoxCentered(midX, d.ROAD_SURFACE_Y - 0.35f, side * (swOuter + 0.12f), totalLen, 1.35f, 0.36f, ConcreteTrim)
            // Continuous cast-iron pedestrian balustrade railing (top rail + mid rail)
            val railZ = side * (swOuter - 0.15f)
            mb.addBoxCentered(midX, d.ROAD_SURFACE_Y + d.RAILING_HEIGHT + 0.2f, railZ, totalLen, 0.18f, 0.18f, IronRailing)
            mb.addBoxCentered(midX, d.ROAD_SURFACE_Y + 0.85f, railZ, totalLen, 0.12f, 0.12f, IronRailing)
        }

        // Crisp road lane markings: dashed centerline + solid shoulder lines
        var mx = xStart + 6f
        while (mx < xEnd - 6f) {
            mb.addBoxCentered(mx, d.ROAD_SURFACE_Y + 0.19f, 0f, 4.6f, 0.04f, 0.22f, LaneMarking)
            mx += 10.5f
        }
        for (side in floatArrayOf(-1f, 1f)) {
            mb.addBoxCentered(midX, d.ROAD_SURFACE_Y + 0.19f, side * (d.ROAD_CARRIAGEWAY_HALF_Z - 0.35f), totalLen - 6f, 0.04f, 0.16f, LaneMarking)
        }

        // Vertical railing posts + classic bridge street lamps every 19 m
        var rx = xStart + 4f
        var lampCount = 0
        while (rx < xEnd - 4f) {
            for (side in floatArrayOf(-1f, 1f)) {
                mb.addBoxCentered(rx, d.ROAD_SURFACE_Y + 0.85f, side * (d.SIDEWALK_OUTER_HALF_Z - 0.15f), 0.18f, 1.25f, 0.18f, IronRailing)
                if (lampCount % 2 == 0) {
                    val lz = side * (d.SIDEWALK_OUTER_HALF_Z - 0.28f)
                    val poleTop = d.ROAD_SURFACE_Y + 6.4f
                    lamps.addCylinderY(rx, lz, d.ROAD_SURFACE_Y + 0.4f, poleTop, 0.18f, 0.11f, 6, IronRailing)
                    // Curved bracket arm leaning over roadway
                    val armEndZ = lz - side * 1.4f
                    lamps.addBeam(Vec3(rx, poleTop - 0.2f, lz), Vec3(rx, poleTop + 0.4f, armEndZ), 0.08f, 0.08f, IronRailing)
                    lamps.addIcoSphereApprox(rx, poleTop + 0.15f, armEndZ, 0.38f, 0.30f, 0.38f, LampGlow, 4, 6)
                }
            }
            rx += 9.5f
            lampCount++
        }
    }

    private fun buildUpperRailwayDeck(mb: MeshBuilder, lamps: MeshBuilder) {
        val d = BridgeDimensions
        val xStart = d.BRIDGE_WEST_END
        val xEnd = d.BRIDGE_EAST_END
        val totalLen = xEnd - xStart
        val midX = (xStart + xEnd) * 0.5f

        // Monumental upper box girder carrying the double-track electrified railway
        val gH = d.RAIL_BED_Y - d.RAIL_GIRDER_BOTTOM_Y
        mb.addBoxCentered(midX, d.RAIL_GIRDER_BOTTOM_Y + gH * 0.5f, 0f, totalLen, gH, d.RAIL_DECK_HALF_Z * 2f - 0.4f, ConcreteLight, true, 0.48f)

        // Upper deck overhanging cornice & side walkways with railings
        for (side in floatArrayOf(-1f, 1f)) {
            mb.addBoxCentered(midX, d.RAIL_BED_Y - 0.35f, side * (d.RAIL_DECK_HALF_Z + 0.2f), totalLen, 0.85f, 0.65f, ConcreteTrim)
            mb.addBoxCentered(midX, d.RAIL_BED_Y + 1.05f, side * (d.RAIL_DECK_HALF_Z + 0.32f), totalLen, 0.16f, 0.14f, IronRailing)
            mb.addBoxCentered(midX, d.RAIL_BED_Y + 0.55f, side * (d.RAIL_DECK_HALF_Z + 0.32f), totalLen, 0.11f, 0.11f, IronRailing)
        }

        // Raised gravel ballast beds & twin railway tracks (4 steel rails!)
        for (trackSide in floatArrayOf(-1f, 1f)) {
            val tz = trackSide * d.TRACK_Z_OFFSET
            mb.addBoxCentered(midX, d.RAIL_BED_Y + 0.2f, tz, totalLen, 0.4f, 3.0f, RailBallast)
            for (railSide in floatArrayOf(-1f, 1f)) {
                mb.addBoxCentered(midX, d.RAIL_BED_Y + 0.52f, tz + railSide * d.TRACK_GAUGE_HALF, totalLen, 0.18f, 0.12f, SteelRail)
            }
            // Rhythmic concrete/timber sleepers
            var sx = xStart + 2f
            while (sx < xEnd - 2f) {
                mb.addBoxCentered(sx, d.RAIL_BED_Y + 0.40f, tz, 0.32f, 0.12f, 2.35f, ConcreteDark)
                sx += 2.6f
            }
        }

        // Electrification steel H-frame catenary portals & overhead contact wires
        var px = xStart + 18f
        while (px < xEnd - 12f) {
            val pz = d.RAIL_DECK_HALF_Z + 0.1f
            // Left & right steel masts
            mb.addBoxCentered(px, (d.RAIL_BED_Y + d.CATENARY_PORTAL_TOP_Y) * 0.5f, -pz, 0.42f, d.CATENARY_PORTAL_TOP_Y - d.RAIL_BED_Y, 0.42f, SteelDark)
            mb.addBoxCentered(px, (d.RAIL_BED_Y + d.CATENARY_PORTAL_TOP_Y) * 0.5f, pz, 0.42f, d.CATENARY_PORTAL_TOP_Y - d.RAIL_BED_Y, 0.42f, SteelDark)
            // Upper lattice cross-beam
            mb.addBoxCentered(px, d.CATENARY_PORTAL_TOP_Y - 0.3f, 0f, 0.36f, 0.45f, pz * 2f + 0.4f, SteelDark)
            mb.addBoxCentered(px, d.CATENARY_PORTAL_TOP_Y - 1.15f, 0f, 0.24f, 0.22f, pz * 2f, SteelDark)
            // Subtle insulator & track floodlight
            lamps.addIcoSphereApprox(px, d.CATENARY_PORTAL_TOP_Y - 0.65f, 0f, 0.26f, 0.20f, 0.26f, LampGlow, 3, 5)
            // Rail parapet posts near portal
            px += 38.6f
        }

        // Continuous sagging overhead contact wires along both electrified tracks
        for (trackSide in floatArrayOf(-1f, 1f)) {
            val tz = trackSide * d.TRACK_Z_OFFSET
            mb.addBoxCentered(midX, d.CATENARY_WIRE_Y, tz, totalLen, 0.08f, 0.08f, SteelDark)
            mb.addBoxCentered(midX, d.CATENARY_WIRE_Y + 1.05f, tz, totalLen, 0.07f, 0.07f, SteelDark)
        }
    }

    private fun buildKhortytsiaCliff(terrain: MeshBuilder, trees: MeshBuilder) {
        // Dramatic rocky granite bluffs of Khortytsia Island rising from the water on West bank (X < -248 m)
        val rng = Random(1952)
        val nx = 22
        val nz = 28
        val xMin = -680f
        val xMax = -246f
        val zMin = -420f
        val zMax = 420f

        val grid = Array(nx) { i ->
            Array(nz) { j ->
                val tx = i.toFloat() / (nx - 1)
                val tz = j.toFloat() / (nz - 1)
                val x = GlMath.lerp(xMin, xMax, tx)
                val z = GlMath.lerp(zMin, zMax, tz)
                val distShore = xMax - x // 0 at water edge, grows inland

                // Carve a realistic curving rocky shoreline around bridge abutment
                val curve = sin(z * 0.014f) * 26f + cos(z * 0.032f) * 11f
                val effShore = distShore + curve

                // Steep granite cliff rising sharply then rolling into vegetated plateau
                val steepRise = GlMath.smoothStep(0f, 52f, effShore) * 39f
                val upperTerrace = GlMath.smoothStep(46f, 130f, effShore) * 14f
                val rockRough = sin(x * 0.055f + z * 0.048f) * 3.2f + cos(x * 0.11f - z * 0.09f) * 1.9f
                var y = -6f + steepRise + upperTerrace + rockRough * GlMath.smoothStep(0f, 25f, effShore)

                // Flatten a crisp shelf right behind the bridge road/railway approaches
                if (abs(z) < 20f && x < -275f) {
                    val flat = 1f - GlMath.smoothStep(10f, 20f, abs(z))
                    val targetY = if (x > -360f) 49.5f else 50.2f
                    y = GlMath.lerp(y, targetY, flat * GlMath.smoothStep(-260f, -295f, x))
                }
                // Taper gently down far offscreen Z
                val farFade = 1f - 0.35f * GlMath.smoothStep(260f, 420f, abs(z))
                if (y > 0f) y *= farFade
                Vec3(x, y, z)
            }
        }

        for (i in 0 until nx - 1) {
            for (j in 0 until nz - 1) {
                val p00 = grid[i][j]
                val p10 = grid[i + 1][j]
                val p11 = grid[i + 1][j + 1]
                val p01 = grid[i][j + 1]
                val avgY = (p00.y + p10.y + p11.y + p01.y) * 0.25f
                val slope = abs(p10.y - p00.y) + abs(p01.y - p00.y)
                val col = when {
                    avgY < 2.5f -> GraniteWet
                    slope > 5.8f || avgY < 26f -> if ((i + j) % 2 == 0) CliffGraniteA else CliffGraniteB
                    else -> if ((i * 3 + j) % 4 == 0) GrassDry else GrassPlateau
                }
                terrain.addQuad(p00, p01, p11, p10, col)
            }
        }

        // Exposed dramatic Khortytsia granite boulders along shoreline
        for (b in 0 until 26) {
            val bz = rng.nextFloat() * 340f - 170f
            if (abs(bz) < 15f) continue
            val bx = -256f - rng.nextFloat() * 34f
            val by = 1f + rng.nextFloat() * 8f
            val r = 4.5f + rng.nextFloat() * 8f
            terrain.addIcoSphereApprox(bx, by, bz, r * 1.2f, r * 0.78f, r * 1.1f, if (b % 2 == 0) CliffGraniteA else CliffGraniteB, 4, 6)
        }

        // Pines & oaks scattered naturally across the Khortytsia plateau
        for (t in 0 until 85) {
            val tz = rng.nextFloat() * 440f - 220f
            val tx = -298f - rng.nextFloat() * 250f
            if (abs(tz) < 20f) continue // keep bridge approach rail/road corridor clear!
            val distShore = -246f - tx + sin(tz * 0.014f) * 26f + cos(tz * 0.032f) * 11f
            val yBase = -6f + GlMath.smoothStep(0f, 52f, distShore) * 39f + GlMath.smoothStep(46f, 130f, distShore) * 14f
            if (yBase < 24f) continue
            val farFade = 1f - 0.35f * GlMath.smoothStep(260f, 420f, abs(tz))
            val groundY = yBase * farFade - 1.2f
            if (t % 3 != 0) {
                addPineTree(trees, tx, groundY, tz, 9f + rng.nextFloat() * 7f, rng.nextBoolean())
            } else {
                addOakTree(trees, tx, groundY, tz, 7f + rng.nextFloat() * 5f)
            }
        }
    }

    private fun buildLeftBankEmbankment(terrain: MeshBuilder, trees: MeshBuilder) {
        val rng = Random(1984)
        val nx = 20
        val nz = 26
        val xMin = 248f
        val xMax = 680f
        val zMin = -420f
        val zMax = 420f

        val grid = Array(nx) { i ->
            Array(nz) { j ->
                val tx = i.toFloat() / (nx - 1)
                val tz = j.toFloat() / (nz - 1)
                val x = GlMath.lerp(xMin, xMax, tx)
                val z = GlMath.lerp(zMin, zMax, tz)
                val distShore = x - xMin + sin(z * 0.012f) * 22f
                val rise = GlMath.smoothStep(0f, 68f, distShore) * 34f + GlMath.smoothStep(65f, 190f, distShore) * 16f
                val undul = sin(x * 0.04f) * cos(z * 0.035f) * 2.5f
                var y = -6f + rise + undul * GlMath.smoothStep(0f, 40f, distShore)
                if (abs(z) < 20f && x > 275f) {
                    val flat = 1f - GlMath.smoothStep(10f, 20f, abs(z))
                    y = GlMath.lerp(y, 49.0f, flat * GlMath.smoothStep(260f, 295f, x))
                }
                val farFade = 1f - 0.35f * GlMath.smoothStep(260f, 420f, abs(z))
                if (y > 0f) y *= farFade
                Vec3(x, y, z)
            }
        }

        for (i in 0 until nx - 1) {
            for (j in 0 until nz - 1) {
                val p00 = grid[i][j]
                val p10 = grid[i + 1][j]
                val p11 = grid[i + 1][j + 1]
                val p01 = grid[i][j + 1]
                val avgY = (p00.y + p10.y + p11.y + p01.y) * 0.25f
                val col = when {
                    avgY < 2.0f -> GraniteWet
                    avgY < 11.0f -> CliffGraniteB
                    (i + j) % 3 == 0 -> GrassDry
                    else -> GrassPlateau
                }
                terrain.addQuad(p00, p01, p11, p10, col)
            }
        }

        // Embankment park trees on Left Bank
        for (t in 0 until 60) {
            val tz = rng.nextFloat() * 420f - 210f
            val tx = 300f + rng.nextFloat() * 240f
            if (abs(tz) < 22f) continue
            val distShore = tx - 248f + sin(tz * 0.012f) * 22f
            val yBase = -6f + GlMath.smoothStep(0f, 68f, distShore) * 34f + GlMath.smoothStep(65f, 190f, distShore) * 16f
            if (yBase < 14f) continue
            val groundY = yBase * (1f - 0.35f * GlMath.smoothStep(260f, 420f, abs(tz))) - 1.0f
            if (t % 2 == 0) {
                addOakTree(trees, tx, groundY, tz, 7.5f + rng.nextFloat() * 5.5f)
            } else {
                addPineTree(trees, tx, groundY, tz, 8.5f + rng.nextFloat() * 6f, false)
            }
        }
    }

    private fun buildDistantSkyline(skyline: MeshBuilder) {
        // Subtle distant Zaporizhzhia left-bank residential blocks in atmospheric mist
        val rng = Random(2026)
        for (i in 0 until 24) {
            val bx = 445f + rng.nextFloat() * 195f
            val bz = rng.nextFloat() * 460f - 230f
            if (abs(bz) < 28f) continue
            val bw = 14f + rng.nextFloat() * 20f
            val bd = 12f + rng.nextFloat() * 16f
            val bh = 18f + rng.nextFloat() * 42f
            val by = 40f + bh * 0.5f
            skyline.addBoxCentered(bx, by, bz, bw, bh, bd, DistantCity)
            // Subtle lit apartment window dots glowing at night
            if (i % 2 == 0) {
                for (w in 0 until 3) {
                    val wy = 48f + rng.nextFloat() * (bh - 12f)
                    val wz = bz + (rng.nextFloat() - 0.5f) * (bd * 0.65f)
                    skyline.addBoxCentered(bx - bw * 0.5f - 0.15f, wy, wz, 0.25f, 1.5f, 1.8f, DistantWindow)
                }
            }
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
        // Non-uniform density water mesh: dense near bridge & piers, spacious toward horizon
        val steps = 68
        val extent = 1250f
        val verts = FloatArray((steps - 1) * (steps - 1) * 6 * 3)
        var k = 0

        fun mapCoord(i: Int): Float {
            val t = (i.toFloat() / (steps - 1)) * 2f - 1f
            // Quadratic concentration near center for silky waves right under the arches
            val sign = if (t < 0f) -1f else 1f
            return sign * (0.28f * abs(t) + 0.72f * t * t) * extent
        }

        for (i in 0 until steps - 1) {
            val x0 = mapCoord(i)
            val x1 = mapCoord(i + 1)
            for (j in 0 until steps - 1) {
                val z0 = mapCoord(j)
                val z1 = mapCoord(j + 1)
                // tri 1
                verts[k++] = x0; verts[k++] = 0f; verts[k++] = z0
                verts[k++] = x0; verts[k++] = 0f; verts[k++] = z1
                verts[k++] = x1; verts[k++] = 0f; verts[k++] = z1
                // tri 2
                verts[k++] = x0; verts[k++] = 0f; verts[k++] = z0
                verts[k++] = x1; verts[k++] = 0f; verts[k++] = z1
                verts[k++] = x1; verts[k++] = 0f; verts[k++] = z0
            }
        }
        return uploadSimplePosMesh(verts)
    }

    private fun buildSkyDome(): SimplePosMesh {
        val latSteps = 18
        val lonSteps = 32
        val radius = 1750f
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
                // Inward winding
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
            .order(java.nio.ByteOrder.nativeOrder())
            .asFloatBuffer()
        buf.put(verts)
        buf.position(0)
        val vbo = IntArray(1)
        android.opengl.GLES20.glGenBuffers(1, vbo, 0)
        android.opengl.GLES20.glBindBuffer(android.opengl.GLES20.GL_ARRAY_BUFFER, vbo[0])
        android.opengl.GLES20.glBufferData(android.opengl.GLES20.GL_ARRAY_BUFFER, verts.size * 4, buf, android.opengl.GLES20.GL_STATIC_DRAW)
        android.opengl.GLES20.glBindBuffer(android.opengl.GLES20.GL_ARRAY_BUFFER, 0)
        return SimplePosMesh(verts.size / 3, vbo[0])
    }
}
