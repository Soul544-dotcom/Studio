package com.zelagentic.studio.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zelagentic.studio.data.AgentNode
import com.zelagentic.studio.viewmodel.MainViewModel
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

val NodeWidth: Dp = 170.dp
val NodeHeight: Dp = 76.dp

@Composable
fun CanvasScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenCommandCenter: () -> Unit = {},
    onOpenDashboard: () -> Unit = {}
) {
    val project by viewModel.activeProject.collectAsState()
    val selectedNode by viewModel.selectedNode.collectAsState()
    val nodeStatuses by viewModel.nodeStatuses.collectAsState()

    var scale by remember { mutableStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var viewport by remember { mutableStateOf(IntSize.Zero) }
    var linkMode by remember { mutableStateOf(false) }
    var linkFrom by remember { mutableStateOf<String?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val proj = project
    val density = LocalDensity.current

    fun handleTap(node: AgentNode) {
        if (linkMode) {
            val from = linkFrom
            if (from == null) {
                linkFrom = node.id
            } else if (from != node.id) {
                val exists = proj?.connections?.any { it.fromNodeId == from && it.toNodeId == node.id } == true
                if (!exists) viewModel.addConnection(from, node.id)
                linkFrom = null
                linkMode = false
            }
        } else {
            viewModel.selectedNode.value = node
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ZelColors.Background)
            .onSizeChanged { viewport = it }
            .pointerInput(Unit) {
                detectTransformGestures { centroid, pan, zoom, _ ->
                    val newScale = (scale * zoom).coerceIn(0.5f, 2.5f)
                    val ratio = newScale / scale
                    // Zoom around the gesture centroid, then apply the pan.
                    panOffset = centroid - (centroid - panOffset) * ratio + pan
                    scale = newScale
                }
            }
    ) {
        // Dot grid + glowing wires
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 40.dp.toPx() * scale
            if (step > 14f) {
                var gx = ((panOffset.x % step) + step) % step
                while (gx < size.width) {
                    var gy = ((panOffset.y % step) + step) % step
                    while (gy < size.height) {
                        drawCircle(Color(0x22FFFFFF), radius = 1.5f, center = Offset(gx, gy))
                        gy += step
                    }
                    gx += step
                }
            }

            val nw = NodeWidth.toPx() * scale
            val nh = NodeHeight.toPx() * scale
            proj?.connections?.forEach { conn ->
                val from = proj.nodes.firstOrNull { it.id == conn.fromNodeId }
                val to = proj.nodes.firstOrNull { it.id == conn.toNodeId }
                if (from != null && to != null) {
                    val start = Offset(from.x * scale + panOffset.x + nw, from.y * scale + panOffset.y + nh / 2f)
                    val end = Offset(to.x * scale + panOffset.x, to.y * scale + panOffset.y + nh / 2f)

                    // Horizontal-tangent Bezier: control points pushed out along x.
                    val dx = max(abs(end.x - start.x) / 2f, 60f * scale)
                    val path = Path().apply {
                        moveTo(start.x, start.y)
                        cubicTo(start.x + dx, start.y, end.x - dx, end.y, end.x, end.y)
                    }
                    val c1 = if (from.isSenior) ZelColors.Emerald else ZelColors.Purple
                    val c2 = if (to.isSenior) ZelColors.Emerald else ZelColors.Purple
                    val active = nodeStatuses[from.id] == "THINKING" || nodeStatuses[to.id] == "THINKING"
                    val brush = Brush.linearGradient(listOf(c1, c2), start = start, end = end)
                    // Outer glow, mid glow, bright core
                    drawPath(path, brush, alpha = if (active) 0.35f else 0.15f, style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round))
                    drawPath(path, brush, alpha = 0.35f, style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round))
                    drawPath(path, brush, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
                }
            }
        }

        // Nodes. Order: offset -> graphicsLayer(scale) -> pointerInput, so drag deltas arrive
        // in node-local (unscaled) pixels, which equal world units.
        proj?.nodes?.forEach { node ->
            key(node.id) {
                val status = nodeStatuses[node.id] ?: "IDLE"
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (node.x * scale + panOffset.x).roundToInt(),
                                (node.y * scale + panOffset.y).roundToInt()
                            )
                        }
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            transformOrigin = TransformOrigin(0f, 0f)
                        }
                        .pointerInput(node.id) {
                            detectDragGestures(
                                onDragEnd = { viewModel.persistActive() },
                                onDragCancel = { viewModel.persistActive() }
                            ) { change, dragAmount ->
                                change.consume()
                                viewModel.updateNodePosition(node.id, dragAmount.x, dragAmount.y)
                            }
                        }
                        .clickable { handleTap(node) }
                ) {
                    NodeCard(node, status, highlighted = linkFrom == node.id)
                }
            }
        }

        // Floating UI: top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .align(Alignment.TopStart),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(ZelColors.Surface.copy(alpha = 0.85f))
                    .border(1.dp, ZelColors.Border, CircleShape)
            ) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = ZelColors.TextPrimary)
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = proj?.name ?: "Project",
                    color = ZelColors.TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = when {
                        linkMode && linkFrom == null -> "Link: tap the source node"
                        linkMode -> "Link: tap the target node"
                        else -> "${proj?.nodes?.size ?: 0} nodes · ${proj?.connections?.size ?: 0} wires"
                    },
                    color = if (linkMode) ZelColors.Amber else ZelColors.TextMuted,
                    fontSize = 12.sp
                )
            }
        }

        // Floating UI: bottom toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GlowButton(
                text = "+ NODE",
                onClick = { showAddDialog = true },
                modifier = Modifier.weight(1f)
            )
            GlowButton(
                text = if (linkMode) "CANCEL" else "LINK",
                onClick = {
                    linkMode = !linkMode
                    linkFrom = null
                },
                modifier = Modifier.weight(1f),
                accent = if (linkMode) ZelColors.Amber else ZelColors.Purple
            )
            GlowButton(
                text = "COMMAND",
                onClick = onOpenCommandCenter,
                modifier = Modifier.weight(1f)
            )
            GlowButton(
                text = "WEB",
                onClick = onOpenDashboard,
                modifier = Modifier.weight(1f),
                accent = ZelColors.Purple
            )
        }

        if (showAddDialog) {
            AddNodeDialog(
                onDismiss = { showAddDialog = false },
                onCreate = { title, type ->
                    val p = proj
                    if (p != null) {
                        val count = p.nodes.size
                        val worldCx = (viewport.width / 2f - panOffset.x) / scale
                        val worldCy = (viewport.height / 2f - panOffset.y) / scale
                        val nodeWpx = with(density) { NodeWidth.toPx() }
                        val nodeHpx = with(density) { NodeHeight.toPx() }
                        val jitter = (count % 6) * 36f
                        viewModel.addNode(
                            AgentNode(
                                id = UUID.randomUUID().toString(),
                                title = title,
                                nodeType = type,
                                x = worldCx - nodeWpx / 2f + jitter,
                                y = worldCy - nodeHpx / 2f + jitter,
                                isSenior = type == "AGENT" && p.nodes.none { it.isSenior }
                            )
                        )
                    }
                    showAddDialog = false
                }
            )
        }

        selectedNode?.let { node ->
            AgentConfigSheet(node = node, viewModel = viewModel)
        }
    }
}

@Composable
private fun AddNodeDialog(onDismiss: () -> Unit, onCreate: (String, String) -> Unit) {
    var title by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("AGENT") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ZelColors.Surface,
        title = { Text("New Node", color = ZelColors.TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                PremiumTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = "Title",
                    modifier = Modifier.fillMaxWidth()
                )
                SectionLabel("Type")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("AGENT", "TOOL", "INPUT").forEach { t ->
                        ZelChip(
                            text = t,
                            selected = type == t,
                            onClick = { type = t },
                            accent = if (t == "AGENT") ZelColors.Emerald else ZelColors.Purple
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onCreate(title.trim().ifBlank { "$type Node" }, type) }) {
                Text("Create", color = ZelColors.Emerald, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = ZelColors.TextMuted) }
        }
    )
}

@Composable
fun NodeCard(node: AgentNode, status: String, highlighted: Boolean = false) {
    // Emerald if Senior, Purple if Worker; status overrides the glow color.
    val base = if (node.isSenior) ZelColors.Emerald else ZelColors.Purple
    val transition = rememberInfiniteTransition(label = "nodePulse")
    val pulse by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "pulse"
    )
    val glow = when {
        highlighted -> ZelColors.Amber
        status == "THINKING" -> ZelColors.Amber.copy(alpha = pulse)
        status == "DONE" -> ZelColors.Emerald
        status == "ERROR" -> ZelColors.Danger
        else -> base
    }
    val shape = RoundedCornerShape(16.dp)
    val role = when {
        node.isSenior -> "SENIOR AGENT"
        node.nodeType == "AGENT" -> "WORKER AGENT"
        else -> node.nodeType
    }

    Box(modifier = Modifier.width(NodeWidth).height(NodeHeight)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .shadow(
                    elevation = if (status == "IDLE") 10.dp else 22.dp,
                    shape = shape,
                    ambientColor = glow,
                    spotColor = glow
                )
                .clip(shape)
                .background(Brush.verticalGradient(listOf(base.copy(alpha = 0.32f), Color(0xFF111729))))
                .border(1.5.dp, glow, shape)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            // Top bevel highlight for the 3D look
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Brush.horizontalGradient(listOf(Color.Transparent, Color(0x66FFFFFF), Color.Transparent)))
            )
            Column(modifier = Modifier.align(Alignment.CenterStart)) {
                Text(role, color = base, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                Text(
                    node.title,
                    color = ZelColors.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    if (status == "IDLE") node.model else status,
                    color = if (status == "IDLE") ZelColors.TextMuted else glow,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        // Connection ports
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = (-5).dp)
                .size(10.dp)
                .background(glow, CircleShape)
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .offset(x = 5.dp)
                .size(10.dp)
                .background(glow, CircleShape)
        )
    }
}
