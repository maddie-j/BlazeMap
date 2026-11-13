package com.eerussianguy.blazemap.lib;

import java.awt.*;
import java.awt.color.ColorSpace;
import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;

public class Colors {
    public static final int ALPHA = 0xFF000000;
    public static final int NO_TINT = -1;
    public static final int WHITE = 0xFFFFFFFF;
    public static final int BLACK = ALPHA;
    public static final int DISABLED = 0xFF666666;
    public static final int UNFOCUSED = 0xFFA0A0A0;
    public static final int LABEL_COLOR = 0xFF404040;
    public static final int WIDGET_BACKGROUND = 0xA0000000;

    protected static final Map<Integer, Float> darknessPointCache = new ConcurrentHashMap<Integer, Float>();

    private static final ColorSpace LINEAR_RGB = ColorSpace.getInstance(ColorSpace.CS_LINEAR_RGB);

    public static int layerBlend(int bottom, int top) {
        if((top & ALPHA) == ALPHA) return top; // top is opaque, use top
        if((top & ALPHA) == 0) return bottom; // top is transparent, use bottom
        if((bottom & ALPHA) == 0) return top; // bottom is transparent, use top

        float point = ((float) (top >> 24)) / 255F;
        return 0xFF000000 | interpolate(bottom, 0, top, 1, point);
    }

    public static int interpolate(int color1, float key1, int color2, float key2, float point) {
        point = (point - key1) / (key2 - key1);
        int b0 = interpolate((color1 >> 24) & 0xFF, (color2 >> 24) & 0xFF, point);
        int b1 = interpolate((color1 >> 16) & 0xFF, (color2 >> 16) & 0xFF, point);
        int b2 = interpolate((color1 >> 8) & 0xFF, (color2 >> 8) & 0xFF, point);
        int b3 = interpolate(color1 & 0xFF, color2 & 0xFF, point);
        return b0 << 24 | b1 << 16 | b2 << 8 | b3;
    }

    public static int interpolate(int a, int b, float p) {
        a *= (1F - p);
        b *= p;
        return Math.max(0, Math.min(255, a + b));
    }

    public static int multiplyRGB(int a, int b) {
        int _r = multiplyChannel((a >> 16) & 0xFF, (b >> 16) & 0xFF);
        int _g = multiplyChannel((a >>  8) & 0xFF, (b >>  8) & 0xFF);
        int _b = multiplyChannel(a & 0xFF, b & 0xFF);
        return (_r << 16) | (_g << 8) | _b;
    }

    public static int multiplyChannel(float a, float b) {
        return 0xFF & (int) (a * b / 255F);
    }

    public static int setAlpha(int color, byte alpha) {
        return (alpha << 24) | (color & 0x00FFFFFF);
    }

    public static float interpolate(float a, float b, float p) {
        a *= (1F - p);
        b *= p;
        return Math.max(0, Math.min(1.0f, a + b));
    }


    /**
     * This is a value to represent the lessening light as it attenuates while passing through semitransparent objects.
     * Will always be in the range [0 - 0.96667] (aka 0 to almost but not quite 1).
     * Higher is more shadowed.
     * 
     * @param depth How many transparent blocks the light has passed through
     */
    public static float getDarknessPoint(int depth) {
        return darknessPointCache.computeIfAbsent(depth, (size) -> {
            return Math.min(2.90f, 0.375f * (float)Math.log(size + 1)) / 3;
        });
    }


    /**
     * Calculate the colour of the bottom block as seen through the top block
     * 
     * @param top The higher block colour values
     * @param bottom The lower block colour values
     * @param depth How many transparent blocks are above this one
     * @return
     */
    public static float[] filterARGB(float[] top, float[] bottom, int depth) {
        // Adjust bottom brightness for light attenuation
        float point = getDarknessPoint(depth);

        for (int i = 1; i < 4; i++) {
            // Attenuate from depth
            bottom[i] -= bottom[i] * (point);

            // Filter the below colour through the above colour
            bottom[i] = interpolate(bottom[i], top[i], top[0]);
        }

        // Adjust opacity
        bottom[0] = 1 - ((1 - bottom[0]) * (1 - top[0]));

        return bottom;
    }

    public static int abgr(Color color) {
        return color.getAlpha() << 24 | color.getBlue() << 16 | color.getGreen() << 8 | color.getRed();
    }

    public static int abgr(int color) {
        int r = color & 0xFF0000;
        int b = color & 0x0000FF;
        color &= 0xFF00FF00;
        return color | (b << 16) | (r >> 16);
    }

    public static int HSB2RGB(float[] hsb) {
        return Color.HSBtoRGB(hsb[0], hsb[1], hsb[2]);
    }

    public static int HSB2RGB(float h, float s, float b) {
        return Color.HSBtoRGB(h, s, b);
    }

    public static float[] RGB2HSB(int color) {
        float[] hsb = new float[3];
        int r = (color & 0xFF0000) >> 16;
        int g = (color & 0xFF00) >> 8;
        int b =  color & 0xFF;
        Color.RGBtoHSB(r, g, b, hsb);
        return hsb;
    }

    public static int randomBrightColor() {
        float hue = ((float) (System.nanoTime() / 1000) % 360) / 360F;
        return Color.HSBtoRGB(hue, 1, 1);
    }

    public static float[] decomposeRGBA(int color) {
        float a = ((color >> 24) & 0xFF) / 255f;
        float r = ((color >> 16) & 0xFF) / 255f;
        float g = ((color >> 8) & 0xFF) / 255f;
        float b = ((color) & 0xFF) / 255f;
        return new float[] {a, r, g, b};
    }
    public static float[] decomposeRGBA(int color, float[] arr) {
        arr[0] = ((color >> 24) & 0xFF) / 255f;
        arr[1] = ((color >> 16) & 0xFF) / 255f;
        arr[2] = ((color >> 8) & 0xFF) / 255f;
        arr[3] = ((color) & 0xFF) / 255f;
        return arr;
    }

    public static int recomposeRGBA(float[] color) {
        int a = (((int)(color[0] * 255f)) & 0xFF);
        int r = (((int)(color[1] * 255f)) & 0xFF);
        int g = (((int)(color[2] * 255f)) & 0xFF);
        int b = (((int)(color[3] * 255f)) & 0xFF);
        return a << 24 | r << 16 | g << 8 | b;
    }

    public static float[] decomposeRGB(int color) {
        float r = ((color >> 16) & 0xFF) / 255f;
        float g = ((color >> 8) & 0xFF) / 255f;
        float b = ((color) & 0xFF) / 255f;
        return new float[] {r, g, b};
    }

    public static int[] decomposeIntRGBA(int color) {
        int a = (int)((color >> 24) & 0xFF);
        int r = (int)((color >> 16) & 0xFF);
        int g = (int)((color >> 8) & 0xFF);
        int b = (int)((color) & 0xFF);
        return new int[] {a, r, g, b};
    }


    public static enum BMColorSpace {
        RGB,
        Linear,
        OKLab
    }

    public static int avgTextureColors(TextureAtlasSprite texture) {
        // Original
        // return avgTexColor(texture, BMColorSpace.RGB);

        // Linear RGB
        // return avgTexColor(texture, BMColorSpace.Linear);

        // OKLab
        return avgTexColor(texture, BMColorSpace.OKLab);

    }

    public static int avgColors(Collection<Integer> colors) {
        // Original
        // return avgUsingCS(colors, BMColorSpace.RGB);

        // Linear RGB
        // return avgUsingCS(colors, BMColorSpace.Linear);

        // OKLab
        return avgUsingCS(colors, BMColorSpace.OKLab);

    }

    public static int avgTexColor(TextureAtlasSprite texture, BMColorSpace cs) {
        int R = 0, G = 1, B = 2;

        float[] rgb = new float[3];
        float total = 0;

        int w = texture.getWidth(), h = texture.getHeight();

        for(int x = 0; x < w; x++) {
            for(int y = 0; y < h; y++) {
                int pR = 3, pG = 2, pB = 1;

                float[] pixel = Colors.decomposeRGBA(texture.getPixelRGBA(0, x, y));

                float alpha = pixel[0];
                if(alpha < 0.05F) continue;

                if (cs != BMColorSpace.RGB) {
                    pixel = new float[] {pixel[pR], pixel[pG], pixel[pB]};
                    pixel = LINEAR_RGB.fromRGB(pixel);

                    if (cs == BMColorSpace.OKLab) {
                        pixel = linRGB2OKLab(pixel);
                    }

                    pR = 0;
                    pG = 1;
                    pB = 2;
                }

                rgb[R] += (pixel[pR] * alpha);
                rgb[G] += (pixel[pG] * alpha);
                rgb[B] += (pixel[pB] * alpha);
                total += alpha;
            }
        }

        // prevent dumb math and division by zero early
        if(total == 0) return 0;

        rgb[R] /= total;
        rgb[G] /= total;
        rgb[B] /= total;

        if (cs != BMColorSpace.RGB) {
            if (cs == BMColorSpace.OKLab) {
                rgb = OKLab2linRGB(rgb);
            }

            rgb = LINEAR_RGB.toRGB(rgb);
        }

        rgb[R] *= 255;
        rgb[G] *= 255;
        rgb[B] *= 255;

        return 0xFF000000 | ((int)rgb[R] << 16) | ((int)rgb[G] << 8) | (int)rgb[B];
    }

    public static int avgUsingCS(Collection<Integer> colors, BMColorSpace cs) {
        if (colors.size() == 1) return colors.iterator().next();

        // Just for some syntactic sugar
        int R = 0, G = 1, B = 2;

        float[] rgb = new float[3];
        float total = 0;

        for (int color : colors) {
            int pR = 1, pG = 2, pB = 3;

            float[] pixel = Colors.decomposeRGBA(color);

            float alpha = pixel[0];
            if(alpha < 0.05F) continue;

            if (cs != BMColorSpace.RGB) {
                pixel = new float[] {pixel[pR], pixel[pG], pixel[pB]};
                pixel = LINEAR_RGB.fromRGB(pixel);

                if (cs == BMColorSpace.OKLab) {
                    pixel = linRGB2OKLab(pixel);
                }

                pR = 0;
                pG = 1;
                pB = 2;
            }

            rgb[R] += (pixel[pR] * alpha);
            rgb[G] += (pixel[pG] * alpha);
            rgb[B] += (pixel[pB] * alpha);
            total += alpha;
        }

        // prevent dumb math and division by zero early
        if(total == 0) return 0;

        rgb[R] /= total;
        rgb[G] /= total;
        rgb[B] /= total;

        if (cs != BMColorSpace.RGB) {
            if (cs == BMColorSpace.OKLab) {
                rgb = OKLab2linRGB(rgb);
            }

            rgb = LINEAR_RGB.toRGB(rgb);
        }

        rgb[R] *= 255;
        rgb[G] *= 255;
        rgb[B] *= 255;

        float a = (255 * total / (float)colors.size());

        return ((int)a << 24) | ((int)rgb[R] << 16) | ((int)rgb[G] << 8) | (int)rgb[B];
    }

    // Reference: https://bottosson.github.io/posts/oklab/#converting-from-linear-srgb-to-oklab
    public static float[] linRGB2OKLab(float[] color) {
        int R = 0, G = 1, B = 2;

        float l = 0.4122214708f * color[R] + 0.5363325363f * color[G] + 0.0514459929f * color[B];
        float m = 0.2119034982f * color[R] + 0.6806995451f * color[G] + 0.1073969566f * color[B];
        float s = 0.0883024619f * color[R] + 0.2817188376f * color[G] + 0.6299787005f * color[B];

        l = (float)Math.cbrt(l);
        m = (float)Math.cbrt(m);
        s = (float)Math.cbrt(s);

        return new float[] {
            0.2104542553f * l + 0.7936177850f * m - 0.0040720468f * s,
            1.9779984951f * l - 2.4285922050f * m + 0.4505937099f * s,
            0.0259040371f * l + 0.7827717662f * m - 0.8086757660f * s,
        };
    }

    // Reference: https://bottosson.github.io/posts/oklab/#converting-from-linear-srgb-to-oklab
    public static float[] OKLab2linRGB(float[] color) {
        int L = 0, a = 1, b = 2;

        float l = color[L] + 0.3963377774f * color[a] + 0.2158037573f * color[b];
        float m = color[L] - 0.1055613458f * color[a] - 0.0638541728f * color[b];
        float s = color[L] - 0.0894841775f * color[a] - 1.2914855480f * color[b];

        l = l * l * l;
        m = m * m * m;
        s = s * s * s;

        return new float[]{
            +4.0767416621f * l - 3.3077115913f * m + 0.2309699292f * s,
            -1.2684380046f * l + 2.6097574011f * m - 0.3413193965f * s,
            -0.0041960863f * l - 0.7034186147f * m + 1.7076147010f * s,
        };
    }
}
