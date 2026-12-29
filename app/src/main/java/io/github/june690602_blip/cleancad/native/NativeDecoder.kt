package io.github.june690602_blip.cleancad.native

import io.github.june690602_blip.cleancad.model.BoundingBox
import io.github.june690602_blip.cleancad.model.EntityColor
import io.github.june690602_blip.cleancad.model.Dxf3DFace
import io.github.june690602_blip.cleancad.model.Drawing
import io.github.june690602_blip.cleancad.model.DxfArc
import io.github.june690602_blip.cleancad.model.DxfCircle
import io.github.june690602_blip.cleancad.model.DxfDimension
import io.github.june690602_blip.cleancad.model.DxfEllipse
import io.github.june690602_blip.cleancad.model.DxfEntity
import io.github.june690602_blip.cleancad.model.DxfHatch
import io.github.june690602_blip.cleancad.model.DxfLeader
import io.github.june690602_blip.cleancad.model.DxfLine
import io.github.june690602_blip.cleancad.model.DxfLwPolyline
import io.github.june690602_blip.cleancad.model.DxfMText
import io.github.june690602_blip.cleancad.model.DxfPoint
import io.github.june690602_blip.cleancad.model.DxfPolyline
import io.github.june690602_blip.cleancad.model.DxfSolid
import io.github.june690602_blip.cleancad.model.DxfSpline
import io.github.june690602_blip.cleancad.model.DxfText
import io.github.june690602_blip.cleancad.model.Layer
import io.github.june690602_blip.cleancad.model.Vec2
import io.github.june690602_blip.cleancad.render.worldBounds
import io.github.june690602_blip.cleancad.render.SpatialIndex
import java.nio.ByteBuffer
import java.nio.ByteOrder

object NativeDecoder {

    fun decode(bytes: ByteArray): Drawing {
        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val magic = buf.int
        require(magic == NativeProtocol.MAGIC) {
            "잘못된 magic: 0x${magic.toUInt().toString(16)}"
        }
        val version = buf.short.toInt()
        require(version == NativeProtocol.VERSION) {
            "지원하지 않는 프로토콜 버전: $version (필요: ${NativeProtocol.VERSION})"
        }
        buf.short  // reserved
        val numLayers = buf.int
        val numEntities = buf.int
        val extentsPresent = buf.int

        val nativeExtents = if (extentsPresent == 1) {
            BoundingBox(buf.double, buf.double, buf.double, buf.double)
        } else null

        val layers = decodeLayers(buf, numLayers)
        val (entities, entityColors) = decodeEntities(buf, numEntities, layers)

        // Recompute visible drawing bounds from decoded entities.
        // Header extents and percentile-trimmed bounds can omit detached sheets/details.
        // Never discard the outer 5%: CAD drawings commonly contain several distant views.
        val computedExtents = computeExtents(entities).first
        val extents = computedExtents ?: nativeExtents
        val displayExtents = extents

        return Drawing(entities, layers, extents, displayExtents, entityColors)
    }

    /**
     * Compute complete extents from all decoded geometry and renderable annotation.
     * Do not percentile-trim: detached detail views are legitimate drawing content.
     */
    private fun computeExtents(entities: List<DxfEntity>): Pair<BoundingBox?, BoundingBox?> {
        if (entities.isEmpty()) return null to null
        var minX = Double.POSITIVE_INFINITY
        var minY = Double.POSITIVE_INFINITY
        var maxX = Double.NEGATIVE_INFINITY
        var maxY = Double.NEGATIVE_INFINITY
        var any = false

        for (entity in entities) {
            val bounds = SpatialIndex.boundsFor(entity) ?: entity.worldBounds() ?: continue
            if (!bounds.minX.isFinite() || !bounds.minY.isFinite() ||
                !bounds.maxX.isFinite() || !bounds.maxY.isFinite()) continue
            any = true
            minX = minOf(minX, bounds.minX)
            minY = minOf(minY, bounds.minY)
            maxX = maxOf(maxX, bounds.maxX)
            maxY = maxOf(maxY, bounds.maxY)
        }

        val complete = if (any && minX <= maxX && minY <= maxY)
            BoundingBox(minX, minY, maxX, maxY) else null
        return complete to complete
    }

    private fun decodeLayers(buf: ByteBuffer, count: Int): List<Layer> =
        List(count) {
            val nameLen = buf.short.toInt() and 0xFFFF
            val nameBytes = ByteArray(nameLen)
            buf.get(nameBytes)
            val name = String(nameBytes, Charsets.UTF_8)
            val colorIndex = buf.short.toInt()
            buf.int   // rgb (Task 9에서 사용)
            buf.get() // flags (Task 9에서 사용)
            Layer(name, colorIndex)
        }

    private fun decodeEntities(
        buf: ByteBuffer, count: Int, layers: List<Layer>
    ): Pair<List<DxfEntity>, List<EntityColor>> {
        val entities = ArrayList<DxfEntity>(count)
        val colors = ArrayList<EntityColor>(count)
        repeat(count) {
            val typeId = buf.get().toInt() and 0xFF
            val layerIdx = buf.int
            val colorIdx = buf.short.toInt()
            val rgb = buf.int
            val layerName = layerNameAt(layers, layerIdx)
            val entity: DxfEntity? = when (typeId) {
                NativeProtocol.TYPE_LINE        -> decodeLine(buf, layerName)
                NativeProtocol.TYPE_POINT       -> decodePoint(buf, layerName)
                NativeProtocol.TYPE_CIRCLE      -> decodeCircle(buf, layerName)
                NativeProtocol.TYPE_ARC         -> decodeArc(buf, layerName)
                NativeProtocol.TYPE_LWPOLYLINE  -> decodeLwPolyline(buf, layerName)
                NativeProtocol.TYPE_POLYLINE_2D -> decodePolyline(buf, layerName)
                NativeProtocol.TYPE_POLYLINE_3D -> decodePolyline(buf, layerName)
                NativeProtocol.TYPE_TEXT        -> decodeText(buf, layerName)
                NativeProtocol.TYPE_MTEXT       -> decodeMText(buf, layerName)
                NativeProtocol.TYPE_3DFACE      -> decode3dFace(buf, layerName)
                NativeProtocol.TYPE_SOLID       -> decodeSolid(buf, layerName)
                NativeProtocol.TYPE_HATCH       -> decodeHatch(buf, layerName)
                NativeProtocol.TYPE_DIMENSION   -> decodeDimension(buf, layerName)
                NativeProtocol.TYPE_LEADER      -> decodeLeader(buf, layerName)
                NativeProtocol.TYPE_ELLIPSE     -> decodeEllipse(buf, layerName)
                NativeProtocol.TYPE_SPLINE      -> decodeSpline(buf, layerName)
                else -> { skipUnknownPayload(buf, typeId); null }
            }
            if (entity != null) {
                entities.add(entity)
                colors.add(EntityColor(colorIdx, rgb))
            }
        }
        return entities to colors
    }

    private fun layerNameAt(layers: List<Layer>, idx: Int): String =
        if (idx in layers.indices) layers[idx].name else "0"

    private fun decodeLine(buf: ByteBuffer, layer: String): DxfLine {
        val sx = buf.double; val sy = buf.double
        val ex = buf.double; val ey = buf.double
        return DxfLine(layer, Vec2(sx, sy), Vec2(ex, ey))
    }

    private fun decodePoint(buf: ByteBuffer, layer: String): DxfPoint {
        val x = buf.double; val y = buf.double
        return DxfPoint(layer, Vec2(x, y))
    }

    private fun decodeCircle(buf: ByteBuffer, layer: String): DxfCircle {
        val cx = buf.double; val cy = buf.double; val r = buf.double
        return DxfCircle(layer, Vec2(cx, cy), r)
    }

    private fun decodeArc(buf: ByteBuffer, layer: String): DxfArc {
        val cx = buf.double; val cy = buf.double; val r = buf.double
        val start = buf.double; val end = buf.double
        return DxfArc(layer, Vec2(cx, cy), r, start, end)
    }

    private fun decodeLwPolyline(buf: ByteBuffer, layer: String): DxfLwPolyline {
        val closed = buf.get() != 0.toByte()
        val n = buf.int
        val verts = List(n) { Vec2(buf.double, buf.double) }
        return DxfLwPolyline(layer, verts, closed)
    }

    private fun decodePolyline(buf: ByteBuffer, layer: String): DxfPolyline {
        val closed = buf.get() != 0.toByte()
        val n = buf.int
        val verts = List(n) { Vec2(buf.double, buf.double) }
        return DxfPolyline(layer, verts, closed)
    }

    private fun decodeText(buf: ByteBuffer, layer: String): DxfText {
        val ix = buf.double; val iy = buf.double
        val height = buf.double; val rot = buf.double
        val hAlign = buf.int; val vAlign = buf.int
        val len = buf.short.toInt() and 0xFFFF
        val bytes = ByteArray(len); buf.get(bytes)
        return DxfText(layer, Vec2(ix, iy), height, String(bytes, Charsets.UTF_8), rot, hAlign, vAlign)
    }

    private fun decodeMText(buf: ByteBuffer, layer: String): DxfMText {
        val ix = buf.double; val iy = buf.double
        val height = buf.double; val rot = buf.double
        val hAlign = buf.int; val vAlign = buf.int
        val len = buf.short.toInt() and 0xFFFF
        val bytes = ByteArray(len); buf.get(bytes)
        return DxfMText(layer, Vec2(ix, iy), height, String(bytes, Charsets.UTF_8), rot, hAlign, vAlign)
    }

    private fun decode3dFace(buf: ByteBuffer, layer: String): Dxf3DFace {
        val c1 = Vec2(buf.double, buf.double); val c2 = Vec2(buf.double, buf.double)
        val c3 = Vec2(buf.double, buf.double); val c4 = Vec2(buf.double, buf.double)
        return Dxf3DFace(layer, c1, c2, c3, c4)
    }

    private fun decodeSolid(buf: ByteBuffer, layer: String): DxfSolid {
        val c1 = Vec2(buf.double, buf.double); val c2 = Vec2(buf.double, buf.double)
        val c3 = Vec2(buf.double, buf.double); val c4 = Vec2(buf.double, buf.double)
        return DxfSolid(layer, c1, c2, c3, c4)
    }

    private fun decodeEllipse(buf: ByteBuffer, layer: String): DxfEllipse {
        val center = Vec2(buf.double, buf.double)
        val major = Vec2(buf.double, buf.double)
        val ratio = buf.double; val start = buf.double; val end = buf.double
        return DxfEllipse(layer, center, major, ratio, start, end)
    }

    private fun decodeSpline(buf: ByteBuffer, layer: String): DxfSpline {
        val degree = buf.int; val n = buf.int
        val ctrl = List(n) { Vec2(buf.double, buf.double) }
        return DxfSpline(layer, degree, ctrl)
    }

    private fun decodeHatch(buf: ByteBuffer, layer: String): DxfHatch {
        val isSolid = buf.get() != 0.toByte()
        val patternFallback = buf.get() != 0.toByte()
        val minLineSpacing = buf.double
        val numPaths = buf.int
        val paths = List(numPaths) {
            val n = buf.int
            List(n) { Vec2(buf.double, buf.double) }
        }
        val numFill = buf.int
        val fillLines = ArrayList<Vec2>(numFill * 2)
        repeat(numFill) {
            fillLines.add(Vec2(buf.double, buf.double))
            fillLines.add(Vec2(buf.double, buf.double))
        }
        return DxfHatch(layer, isSolid, patternFallback, minLineSpacing, paths, fillLines)
    }

    private fun decodeDimension(buf: ByteBuffer, layer: String): DxfDimension {
        val def = Vec2(buf.double, buf.double)
        val tp = Vec2(buf.double, buf.double)
        val dimType = buf.int
        val len = buf.short.toInt() and 0xFFFF
        val bytes = ByteArray(len); buf.get(bytes)
        return DxfDimension(layer, def, tp, dimType, String(bytes, Charsets.UTF_8))
    }

    private fun decodeLeader(buf: ByteBuffer, layer: String): DxfLeader {
        val n = buf.int
        val verts = List(n) { Vec2(buf.double, buf.double) }
        return DxfLeader(layer, verts)
    }

    /** UNKNOWN 또는 아직 미지원 타입의 페이로드를 건너뛴다. Task 별로 케이스 추가. */
    private fun skipUnknownPayload(buf: ByteBuffer, typeId: Int) {
        if (typeId == NativeProtocol.TYPE_UNKNOWN) {
            val len = buf.short.toInt() and 0xFFFF
            buf.position(buf.position() + len)
        }
        // 그 외 미지원 타입은 후속 Task에서 처리.
    }
}
