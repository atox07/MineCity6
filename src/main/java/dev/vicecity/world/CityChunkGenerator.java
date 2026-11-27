package dev.vicecity.world;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.vicecity.ViceCity;
import dev.vicecity.city.CityLayout;
import dev.vicecity.city.MetroLayout;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraftforge.registries.DeferredRegister;

public final class CityChunkGenerator extends ChunkGenerator {
    public static final MapCodec<CityChunkGenerator> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(BiomeSource.CODEC.fieldOf("biome_source").forGetter(CityChunkGenerator::getBiomeSource),
                            Codec.intRange(1, 2).optionalFieldOf("layout_version", 1)
                                    .forGetter(generator -> generator.layout.schemaVersion()))
                    .apply(instance, CityChunkGenerator::new));
    public static final DeferredRegister<MapCodec<? extends ChunkGenerator>> REGISTRY =
            DeferredRegister.create(Registries.CHUNK_GENERATOR, ViceCity.ID);

    static {
        REGISTRY.register("urban", () -> CODEC);
    }

    private final CityLayout layout;
    private final District district;
    private final MetroWorld metro;

    private CityChunkGenerator(BiomeSource biomes, int layoutVersion) {
        super(biomes);
        district = new District(CityLayout.demo());
        layout = layoutVersion == 2 ? MetroLayout.city().network() : CityLayout.demo();
        metro = layoutVersion == 2 ? new MetroWorld(MetroLayout.city(), district) : null;
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState random, StructureManager structures,
                                                        ChunkAccess chunk) {
        var pos = chunk.getPos();
        int x0 = pos.getMinBlockX(), z0 = pos.getMinBlockZ();
        var cursor = new BlockPos.MutableBlockPos();
        var canvas = new ChunkCanvas(x0, x0 + 15, z0, z0 + 15) {
            @Override
            protected void write(int x, int y, int z, BlockState material) {
                chunk.setBlockState(cursor.set(x, y, z), material, false);
            }
        };
        for (int x = x0; x < x0 + 16; x++) {
            for (int z = z0; z < z0 + 16; z++) ground(canvas, x, z);
        }
        details(canvas, pos.x, pos.z);
        Heightmap.primeHeightmaps(chunk, EnumSet.of(Heightmap.Types.WORLD_SURFACE_WG, Heightmap.Types.OCEAN_FLOOR_WG));
        return CompletableFuture.completedFuture(chunk);
    }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState random) {
        BlockState[] column = column(x, z, level);
        var opaque = type.isOpaque();
        for (int i = column.length - 1; i >= 0; i--) {
            if (opaque.test(column[i])) return level.getMinBuildHeight() + i + 1;
        }
        return level.getMinBuildHeight();
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState random) {
        return new NoiseColumn(level.getMinBuildHeight(), column(x, z, level));
    }

    private BlockState[] column(int x, int z, LevelHeightAccessor level) {
        int floor = level.getMinBuildHeight();
        var states = new BlockState[level.getHeight()];
        Arrays.fill(states, Blocks.AIR.defaultBlockState());
        var canvas = new ChunkCanvas(x, x, z, z) {
            @Override
            protected void write(int bx, int y, int bz, BlockState material) {
                int index = y - floor;
                if (index >= 0 && index < states.length) states[index] = material;
            }
        };
        ground(canvas, x, z);
        details(canvas, x >> 4, z >> 4);
        return states;
    }

    private void ground(ChunkCanvas canvas, int x, int z) {
        if (metro == null) district.ground(canvas, x, z);
        else metro.ground(canvas, x, z);
    }

    private void details(ChunkCanvas canvas, int x, int z) {
        if (metro == null) district.details(canvas, x, z);
        else metro.details(canvas, x, z);
    }

    @Override public int getMinY() { return 0; }
    @Override public int getSeaLevel() { return layout.seaY(); }
    @Override public int getGenDepth() { return layout.height(); }
    @Override public void addDebugScreenInfo(List<String> lines, RandomState random, BlockPos pos) {
        lines.add("Vice City / District v" + layout.schemaVersion());
    }

    @Override
    public void createStructures(RegistryAccess registries, ChunkGeneratorStructureState state,
                                 StructureManager structures, ChunkAccess chunk, StructureTemplateManager templates) {}

    @Override public void applyBiomeDecoration(WorldGenLevel level, ChunkAccess chunk, StructureManager structures) {}
    @Override public void buildSurface(WorldGenRegion region, StructureManager structures, RandomState random, ChunkAccess chunk) {}
    @Override public void spawnOriginalMobs(WorldGenRegion region) {}
    @Override public void applyCarvers(WorldGenRegion region, long seed, RandomState random, BiomeManager biomes,
                                      StructureManager structures, ChunkAccess chunk, GenerationStep.Carving stage) {}
}

