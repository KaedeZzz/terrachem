package com.terrachem.mod.multiblock;

import com.terrachem.mod.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;

/**
 * Enforces intuitive, real-world physical topology rules without hardcoding rigid 3x3x3 blueprints:
 * 1. Pyrolysis Battery: Heaters underneath -> Horizontal Coking Chambers -> Open-air Exhaust Flues on top.
 * 2. Fractionation Column: Vertically stacked Column Sections (1x1 or 2x2) -> Open-air Condenser Fins at top.
 * 3. Bioreactor Vat: Contiguous columnar Glass Fermenter Vat (up to 3x3 footprint) + port separation check.
 * 4. Pump Station: Dry surface motor + vertical pipe/intake shaft -> submerged Intake Grates in water.
 */
public final class MultiblockTopologyScanner {
    private MultiblockTopologyScanner() {}

    public static MultiblockReport scanPyrolysis(Level level, BlockPos origin) {
        Set<BlockPos> members = new HashSet<>();
        members.add(origin);

        // Horizontal BFS at controller Y for Reaction Chambers, Buffer Tanks, and Ports
        Set<BlockPos> chambers = new HashSet<>();
        chambers.add(origin);
        List<BlockPos> ports = new ArrayList<>();
        int bufferTanks = 0;

        Queue<BlockPos> queue = new ArrayDeque<>();
        queue.add(origin);
        int limit = 32;

        while (!queue.isEmpty() && members.size() < limit) {
            BlockPos cur = queue.poll();
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                BlockPos next = cur.relative(dir);
                if (members.contains(next)) continue;
                Block b = level.getBlockState(next).getBlock();
                if (b == ModBlocks.REACTION_CHAMBER.get()) {
                    members.add(next);
                    chambers.add(next);
                    queue.add(next);
                } else if (b == ModBlocks.BUFFER_TANK_MODULE.get()) {
                    members.add(next);
                    bufferTanks++;
                    queue.add(next);
                } else if (b == ModBlocks.ITEM_PORT.get() || b == ModBlocks.FLUID_PORT.get()) {
                    members.add(next);
                    ports.add(next);
                }
            }
        }

        // Check heaters directly below each chamber/controller (or free heat in Nether)
        boolean inNether = level.dimension() == Level.NETHER;
        int heatedUnits = 0;
        for (BlockPos cPos : chambers) {
            BlockPos below = cPos.below();
            if (level.getBlockState(below).is(ModBlocks.HEATER_CHAMBER.get())) {
                members.add(below);
                heatedUnits++;
                collectAttachedPorts(level, below, members, ports);
            } else if (inNether) {
                heatedUnits++;
            }
        }

        if (heatedUnits == 0) {
            return MultiblockReport.invalid("缺少底部燃烧加热室 (须紧贴炉膛正下方)", members);
        }

        // Check open-air Exhaust Flues on top of chambers/controller
        int openFlues = 0;
        int blockedFlues = 0;
        int chimneyDraftBonus = 0;

        for (BlockPos cPos : chambers) {
            BlockPos above = cPos.above();
            if (level.getBlockState(above).is(ModBlocks.EXHAUST_FLUE.get())) {
                int stackHeight = 0;
                BlockPos topFlue = above;
                while (stackHeight < 4 && level.getBlockState(topFlue).is(ModBlocks.EXHAUST_FLUE.get())) {
                    members.add(topFlue);
                    stackHeight++;
                    topFlue = topFlue.above();
                }
                if (level.getBlockState(topFlue).isAir()) {
                    openFlues++;
                    chimneyDraftBonus += Math.max(0, stackHeight - 1);
                } else {
                    blockedFlues++;
                }
            }
        }

        if (openFlues == 0) {
            if (blockedFlues > 0) {
                return MultiblockReport.invalid("排烟烟囱顶部被方块遮挡，无法排烟", members);
            }
            return MultiblockReport.invalid("炉膛顶部缺少排烟烟囱", members);
        }

        boolean portShortCircuit = hasAdjacentPorts(ports);
        double baseSpeed = 1.0 + 0.5 * Math.max(0, heatedUnits - 1) + Math.min(0.45, chimneyDraftBonus * 0.15);
        if (inNether) baseSpeed *= 2.0;
        if (portShortCircuit) baseSpeed *= 0.6;

        String diag = portShortCircuit
                ? "警告: 进出接口贴邻发生返混 (-40%)"
                : (inNether ? "下界高温正常 (" + heatedUnits + " 炉腔)" : "拓扑正常 (" + heatedUnits + " 加热炉腔, " + openFlues + " 烟囱)");

        return new MultiblockReport(true, portShortCircuit, baseSpeed, bufferTanks * 8000, heatedUnits, openFlues, diag, members);
    }

    public static MultiblockReport scanFractionator(Level level, BlockPos origin) {
        Set<BlockPos> members = new HashSet<>();
        members.add(origin);
        List<BlockPos> ports = new ArrayList<>();
        int bufferTanks = 0;

        collectAttachedAccessories(level, origin, members, ports);
        bufferTanks += countBufferAdj(level, origin, members);

        // Scan vertically upward for Column Sections (supports 1x1 slim or 2x2 wide tower)
        List<BlockPos> allSections = new ArrayList<>();
        int maxTowerY = origin.getY();

        for (int dy = 1; dy <= 10; dy++) {
            int y = origin.getY() + dy;
            BlockPos center = new BlockPos(origin.getX(), y, origin.getZ());
            if (!level.getBlockState(center).is(ModBlocks.COLUMN_SECTION.get())) {
                break;
            }
            maxTowerY = y;
            List<BlockPos> layerSections = new ArrayList<>();
            layerSections.add(center);
            members.add(center);

            // Check optional 2x2 expansion around center at this height
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos side = center.relative(d);
                if (level.getBlockState(side).is(ModBlocks.COLUMN_SECTION.get())) {
                    layerSections.add(side);
                    members.add(side);
                }
            }
            for (BlockPos sec : layerSections) {
                collectAttachedAccessories(level, sec, members, ports);
                bufferTanks += countBufferAdj(level, sec, members);
            }
            allSections.addAll(layerSections);
        }

        if (allSections.isEmpty()) {
            return MultiblockReport.invalid("正上方缺少竖直精馏塔节", members);
        }

        // Check Open-Air Condenser Fins at top of column (on top of highest layer or hugging top layer sides)
        int validFins = 0;
        int suffocatedFins = 0;
        Set<BlockPos> checkedFins = new HashSet<>();
        for (BlockPos sec : allSections) {
            if (sec.getY() != maxTowerY) continue;
            BlockPos[] candidates = {sec.above(), sec.north(), sec.south(), sec.east(), sec.west()};
            for (BlockPos cand : candidates) {
                if (!checkedFins.add(cand)) continue;
                if (level.getBlockState(cand).is(ModBlocks.CONDENSER_FIN.get())) {
                    members.add(cand);
                    if (countExposedAirFaces(level, cand) >= 2) {
                        validFins++;
                    } else {
                        suffocatedFins++;
                    }
                }
            }
        }

        if (validFins == 0) {
            if (suffocatedFins > 0) {
                return MultiblockReport.invalid("冷凝散热翅片被实心方块捂死，无法散热", members);
            }
            return MultiblockReport.invalid("塔顶缺少冷凝散热翅片 (需接触空气)", members);
        }

        Holder<Biome> biome = level.getBiome(origin);
        boolean cryoBonus = biome.value().getBaseTemperature() <= 0.15f;
        boolean portShortCircuit = hasAdjacentPorts(ports);

        int heightLayers = maxTowerY - origin.getY();
        double speed = 1.0 + 0.4 * allSections.size() + 0.15 * Math.min(4, validFins);
        if (cryoBonus) speed *= 2.0;
        if (portShortCircuit) speed *= 0.6;

        String diag = portShortCircuit
                ? "警告: 进出接口贴邻发生返混 (-40%)"
                : (cryoBonus ? "寒冷群系双倍冷凝 (" + heightLayers + " 层高塔)" : "拓扑正常 (" + heightLayers + " 层塔节, " + validFins + " 冷凝片)");

        return new MultiblockReport(true, portShortCircuit, speed, bufferTanks * 8000, allSections.size(), validFins, diag, members);
    }

    public static MultiblockReport scanFermenter(Level level, BlockPos origin) {
        Set<BlockPos> members = new HashSet<>();
        members.add(origin);
        Set<BlockPos> vats = new HashSet<>();
        List<BlockPos> fluidPorts = new ArrayList<>();
        List<BlockPos> allPorts = new ArrayList<>();
        int bufferTanks = 0;

        Queue<BlockPos> queue = new ArrayDeque<>();
        queue.add(origin);
        int minX = origin.getX(), maxX = origin.getX();
        int minZ = origin.getZ(), maxZ = origin.getZ();
        int minY = origin.getY(), maxY = origin.getY();

        while (!queue.isEmpty() && vats.size() < 36) {
            BlockPos cur = queue.poll();
            for (Direction dir : Direction.values()) {
                BlockPos next = cur.relative(dir);
                if (members.contains(next)) continue;
                Block b = level.getBlockState(next).getBlock();
                if (b == ModBlocks.FERMENTER_VAT.get()) {
                    // Enforce compact columnar footprint <= 3x3 horizontally and <= 6 tall
                    int nMinX = Math.min(minX, next.getX()), nMaxX = Math.max(maxX, next.getX());
                    int nMinZ = Math.min(minZ, next.getZ()), nMaxZ = Math.max(maxZ, next.getZ());
                    int nMinY = Math.min(minY, next.getY()), nMaxY = Math.max(maxY, next.getY());
                    if (nMaxX - nMinX <= 3 && nMaxZ - nMinZ <= 3 && nMaxY - nMinY <= 6) {
                        minX = nMinX; maxX = nMaxX;
                        minZ = nMinZ; maxZ = nMaxZ;
                        minY = nMinY; maxY = nMaxY;
                        members.add(next);
                        vats.add(next);
                        queue.add(next);
                    }
                } else if (b == ModBlocks.BUFFER_TANK_MODULE.get()) {
                    members.add(next);
                    bufferTanks++;
                } else if (b == ModBlocks.FLUID_PORT.get()) {
                    members.add(next);
                    fluidPorts.add(next);
                    allPorts.add(next);
                } else if (b == ModBlocks.ITEM_PORT.get()) {
                    members.add(next);
                    allPorts.add(next);
                }
            }
        }

        if (vats.isEmpty()) {
            return MultiblockReport.invalid("未连接强化玻璃发酵罐体", members);
        }

        boolean shortCircuit = hasAdjacentPorts(fluidPorts);
        double speed = 1.0 + 0.25 * vats.size();
        if (shortCircuit) speed *= 0.6;

        int bonusTank = vats.size() * 2000 + bufferTanks * 8000;
        String diag = shortCircuit
                ? "警告: 进出液口贴邻发生生水短路 (-40%)"
                : "拓扑正常 (" + vats.size() + " 格发酵罐体)";

        return new MultiblockReport(true, shortCircuit, speed, bonusTank, vats.size(), bufferTanks, diag, members);
    }

    public static MultiblockReport scanPumpStation(Level level, BlockPos origin) {
        Set<BlockPos> members = new HashSet<>();
        members.add(origin);

        // Rule 1: Dry Motor Check (controller must not be submerged in water)
        int waterAroundMotor = 0;
        if (level.getFluidState(origin.above()).isSourceOfType(Fluids.WATER)) {
            return MultiblockReport.invalid("泵站主机泡水短路，请建于水面以上干燥处", members);
        }
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (level.getFluidState(origin.relative(d)).isSourceOfType(Fluids.WATER)) {
                waterAroundMotor++;
            }
        }
        if (waterAroundMotor >= 2) {
            return MultiblockReport.invalid("泵站主机泡水短路，请建于水面以上干燥处", members);
        }

        // Rule 2: Follow downward pipe/grate shaft (up to 16 blocks) to submerged Intake Grates
        Set<BlockPos> submergedGrates = new HashSet<>();
        BlockPos cursor = origin.below();
        int depth = 0;
        Queue<BlockPos> grateQueue = new ArrayDeque<>();

        while (depth < 16) {
            Block b = level.getBlockState(cursor).getBlock();
            if (b == ModBlocks.INDUSTRIAL_PIPE.get()) {
                members.add(cursor);
                cursor = cursor.below();
                depth++;
            } else if (b == ModBlocks.INTAKE_GRATE.get()) {
                members.add(cursor);
                grateQueue.add(cursor);
                break;
            } else {
                break;
            }
        }

        // BFS connected submerged grates horizontally/downward (max 8)
        Set<BlockPos> visitedGrates = new HashSet<>(grateQueue);
        while (!grateQueue.isEmpty() && submergedGrates.size() < 4) {
            BlockPos g = grateQueue.poll();
            if (isSubmergedInWater(level, g)) {
                submergedGrates.add(g);
            }
            for (Direction d : Direction.values()) {
                if (d == Direction.UP) continue;
                BlockPos nb = g.relative(d);
                if (!visitedGrates.contains(nb) && level.getBlockState(nb).is(ModBlocks.INTAKE_GRATE.get())) {
                    visitedGrates.add(nb);
                    members.add(nb);
                    grateQueue.add(nb);
                }
            }
        }

        if (submergedGrates.isEmpty()) {
            return MultiblockReport.invalid("水下未连接浸没在水源中的进水滤网", members);
        }

        Holder<Biome> biome = level.getBiome(origin);
        boolean isBrine = biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_BEACH);
        String mode = isBrine ? "海洋卤水" : "内陆淡水";
        int count = submergedGrates.size();
        String diag = mode + "泵站正常 (" + count + " 水下滤网, " + (count * 250) + " mB/s)";

        return new MultiblockReport(true, false, count, 0, count, depth, diag, members);
    }

    private static boolean isSubmergedInWater(Level level, BlockPos pos) {
        if (level.getFluidState(pos).isSourceOfType(Fluids.WATER)) return true;
        int adjWater = 0;
        for (Direction d : Direction.values()) {
            if (level.getFluidState(pos.relative(d)).isSourceOfType(Fluids.WATER)) {
                adjWater++;
            }
        }
        return adjWater >= 2;
    }

    private static int countExposedAirFaces(Level level, BlockPos pos) {
        int air = 0;
        for (Direction d : Direction.values()) {
            if (d == Direction.DOWN) continue;
            if (level.getBlockState(pos.relative(d)).isAir()) {
                air++;
            }
        }
        return air;
    }

    private static boolean hasAdjacentPorts(List<BlockPos> ports) {
        for (int i = 0; i < ports.size(); i++) {
            for (int j = i + 1; j < ports.size(); j++) {
                if (ports.get(i).distManhattan(ports.get(j)) <= 1) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void collectAttachedPorts(Level level, BlockPos pos, Set<BlockPos> members, List<BlockPos> ports) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos nb = pos.relative(d);
            if (members.contains(nb)) continue;
            Block b = level.getBlockState(nb).getBlock();
            if (b == ModBlocks.ITEM_PORT.get() || b == ModBlocks.FLUID_PORT.get()) {
                members.add(nb);
                ports.add(nb);
            }
        }
    }

    private static void collectAttachedAccessories(Level level, BlockPos pos, Set<BlockPos> members, List<BlockPos> ports) {
        collectAttachedPorts(level, pos, members, ports);
    }

    private static int countBufferAdj(Level level, BlockPos pos, Set<BlockPos> members) {
        int count = 0;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos nb = pos.relative(d);
            if (!members.contains(nb) && level.getBlockState(nb).is(ModBlocks.BUFFER_TANK_MODULE.get())) {
                members.add(nb);
                count++;
            }
        }
        return count;
    }
}
