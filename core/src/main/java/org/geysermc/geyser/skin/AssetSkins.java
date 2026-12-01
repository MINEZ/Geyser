/*
 * Copyright (c) 2019-2026 GeyserMC. http://geysermc.org
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 * THE SOFTWARE.
 *
 * @author GeyserMC
 * @link https://github.com/GeyserMC/Geyser
 */

package org.geysermc.geyser.skin;

import net.kyori.adventure.key.Key;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.geysermc.geyser.GeyserImpl;
import org.geysermc.geyser.api.skin.Skin;
import org.geysermc.geyser.api.skin.SkinData;
import org.geysermc.geyser.api.skin.SkinGeometry;
import org.geysermc.mcprotocollib.auth.texture.TextureModel;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * MINEZ：资源包里的皮肤贴图。Java 版的档案（玩家模型等）可以用 {@code texture} 指定资源包中的皮肤，客户端从资源包读图；
 * 基岩版没有这张图，改从 Geyser 配置目录下的 {@code asset_skins/<命名空间>/<路径>.png} 读同一张图（由服主与资源包同步放置），
 * 例如 {@code minez:entity/player/wide/endvault_warrior} 对应 {@code asset_skins/minez/entity/player/wide/endvault_warrior.png}。
 * 找不到图时返回 null，照原来的方式取皮肤。读过的图（包括找不到的）缓存到 Geyser 重启。
 */
public final class AssetSkins {
    private static final Map<Key, Optional<Skin>> CACHE = new ConcurrentHashMap<>();

    private AssetSkins() {
    }

    /**
     * @param body 档案中的皮肤贴图
     * @param model 档案中的模型（为 null 时按路径判断：含 {@code /slim/} 为纤细模型）
     * @return 皮肤数据，没有这张图时为 null
     */
    public static @Nullable SkinData skinData(Key body, @Nullable TextureModel model) {
        Skin skin = CACHE.computeIfAbsent(body, AssetSkins::load).orElse(null);
        if (skin == null) {
            return null;
        }
        boolean slim = model != null ? model == TextureModel.SLIM : body.value().contains("/slim/");
        return new SkinData(skin, SkinProvider.EMPTY_CAPE, slim ? SkinGeometry.SLIM : SkinGeometry.WIDE);
    }

    private static Optional<Skin> load(Key body) {
        Path file = GeyserImpl.getInstance().configDirectory().resolve("asset_skins").resolve(body.namespace()).resolve(body.value() + ".png");
        if (!Files.isRegularFile(file)) {
            GeyserImpl.getInstance().getLogger().debug("No asset skin for " + body + " at " + file);
            return Optional.empty();
        }
        try {
            BufferedImage image = ImageIO.read(file.toFile());
            if (image == null) {
                return Optional.empty();
            }
            byte[] data = SkinProvider.bufferedImageToImageData(image);
            image.flush();
            return Optional.of(new Skin("minez_asset_" + body.namespace() + "_" + body.value().replace('/', '_'), data));
        } catch (IOException e) {
            GeyserImpl.getInstance().getLogger().warning("Failed to read asset skin " + file + ": " + e.getMessage());
            return Optional.empty();
        }
    }
}
