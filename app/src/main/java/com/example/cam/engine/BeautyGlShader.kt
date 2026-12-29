package com.example.cam.engine

/**
 * Natural "Real Skin Pro" 3-pass OpenGL ES 2.0 portrait retouching shader designed to match
 * [BeautyFilterEngine] visibly in real time on the camera screen:
 *
 * 1. **Smart Edge-Aware Chroma Denoise**: Cleans night-time ISO color blotches on walls,
 *    clothing, and shadow skin without softening real contours.
 * 2. **True Frequency Separation Composite**: Uses clean `lerp(src, blur + keptPore, w)` math
 *    (no double-attenuation) so presets like Glowing, Korea Soft, and Bersih appear **immediately**
 *    on the viewfinder while preserving 3D cheekbones, nose bridge, jawline, and natural pores.
 * 3. **Soft Luminous Radiance Glow**: Adds subtle healthy midtone-to-highlight bloom strictly
 *    inside skin areas so "Glowing" visibly glows live on screen.
 * 4. **Edge-Gated Micro-Clarity**: Enhances crisp eyelashes, brows, and hair edges without
 *    amplifying flat wall ISO noise.
 * 5. **Soft-Knee T-Zone Highlight Roll-Off & Photographic S-Curve**: Controls forehead glare
 *    naturally while keeping hair, brows, and eyes deep and crisp.
 *
 * Runs at 30-60 fps on both 32-bit and 64-bit Android GPUs (1 OES + 1 RGBA fetch/px).
 */
object BeautyGlShader {

    const val OES_VERTEX_SHADER = """
        attribute vec4 aPosition;
        attribute vec2 aTexCoord;

        uniform mat4 uSTMatrix;
        uniform vec2 uCropScale;

        varying vec2 vOesCoord;
        varying vec2 vScreenCoord;

        void main() {
            gl_Position = aPosition;
            vScreenCoord = aTexCoord;
            vec2 centered = (aTexCoord - 0.5) * uCropScale + 0.5;
            vOesCoord = (uSTMatrix * vec4(centered, 0.0, 1.0)).xy;
        }
    """

    const val QUAD_VERTEX_SHADER = """
        attribute vec4 aPosition;
        attribute vec2 aTexCoord;

        varying vec2 vTexCoord;

        void main() {
            gl_Position = aPosition;
            vTexCoord = aTexCoord;
        }
    """

    const val DOWNSCALE_OES_FRAGMENT = """
        #extension GL_OES_EGL_image_external : require
        precision mediump float;

        uniform samplerExternalOES uOesTexture;
        varying vec2 vOesCoord;

        void main() {
            gl_FragColor = vec4(texture2D(uOesTexture, vOesCoord).rgb, 1.0);
        }
    """

    const val SEPARABLE_BLUR_FRAGMENT = """
        precision mediump float;

        uniform sampler2D uInputTexture;
        uniform vec2 uTexelStep;

        varying vec2 vTexCoord;

        void main() {
            vec3 sum = texture2D(uInputTexture, vTexCoord).rgb * 0.227027;
            vec2 off1 = uTexelStep * 1.38461538;
            vec2 off2 = uTexelStep * 3.23076923;
            sum += texture2D(uInputTexture, vTexCoord + off1).rgb * 0.31621622;
            sum += texture2D(uInputTexture, vTexCoord - off1).rgb * 0.31621622;
            sum += texture2D(uInputTexture, vTexCoord + off2).rgb * 0.07027027;
            sum += texture2D(uInputTexture, vTexCoord - off2).rgb * 0.07027027;
            gl_FragColor = vec4(sum, 1.0);
        }
    """

    const val COMPOSITE_FRAGMENT = """
        #extension GL_OES_EGL_image_external : require
        precision mediump float;

        uniform samplerExternalOES uOesTexture;
        uniform sampler2D uBlurTexture;
        uniform float uEnabled;
        uniform float uHasBlur;
        uniform float uSmooth;
        uniform float uBrighten;
        uniform float uWarmth;
        uniform float uDeShine;
        uniform float uClarity;
        uniform float uTemperature;

        varying vec2 vOesCoord;
        varying vec2 vScreenCoord;

        const vec3 W_LUMA = vec3(0.299, 0.587, 0.114);

        // Smooth saturation-aware YCbCr skin detector tuned for live YUV streams & Indonesian tones
        float computeSkinMask(vec3 rgb, float y) {
            if (y < 0.08 || y > 0.97) return 0.0;
            float maxC = max(rgb.r, max(rgb.g, rgb.b));
            float minC = min(rgb.r, min(rgb.g, rgb.b));
            float sat = maxC - minC;
            if (sat < 0.04) return 0.0;
            if (rgb.r <= rgb.g * 0.96 || rgb.r <= rgb.b * 1.01) return 0.0;

            float cb = 0.5 - 0.168736 * rgb.r - 0.331264 * rgb.g + 0.5 * rgb.b;
            float cr = 0.5 + 0.5 * rgb.r - 0.418688 * rgb.g - 0.081312 * rgb.b;

            float wCb = smoothstep(0.27, 0.35, cb) * (1.0 - smoothstep(0.495, 0.55, cb));
            float wCr = smoothstep(0.48, 0.54, cr) * (1.0 - smoothstep(0.68, 0.745, cr));
            float wLuma = smoothstep(0.08, 0.20, y) * (1.0 - smoothstep(0.91, 0.98, y));
            float wSat = smoothstep(0.04, 0.115, sat);
            return clamp(wCb * wCr * wLuma * wSat, 0.0, 1.0);
        }

        // Subtle photographic S-curve keeps hair/brows rich black & 3D contour crisp
        vec3 applySoftSCurve(vec3 c, float strength) {
            vec3 x = clamp(c, 0.0, 1.0);
            vec3 s = x * x * (3.0 - 2.0 * x);
            return x + (s - x) * (strength * 2.2);
        }

        void main() {
            vec3 src = texture2D(uOesTexture, vOesCoord).rgb;

            if (uEnabled < 0.5) {
                gl_FragColor = vec4(src, 1.0);
                return;
            }

            float srcLuma = dot(src, W_LUMA);
            float skinMask = computeSkinMask(src, srcLuma);
            vec3 outColor = src;
            float blurLumaRef = srcLuma;

            if (uHasBlur > 0.5) {
                vec3 blur = texture2D(uBlurTexture, vScreenCoord).rgb;
                float blurLuma = dot(blur, W_LUMA);
                blurLumaRef = blurLuma;
                vec3 diffVec = src - blur;
                float detailY = srcLuma - blurLuma;
                float absDetail = abs(detailY);

                // 1) Smart edge-aware chroma denoise (cleans night ISO color speckles on walls & hair)
                float chromaGuard = 1.0 - smoothstep(0.045, 0.15, absDetail);
                vec3 srcChroma = src - vec3(srcLuma);
                vec3 blurChroma = blur - vec3(blurLuma);
                vec3 cleanChroma = mix(srcChroma, blurChroma, 0.45 * chromaGuard);
                float bgLumaDenoise = (1.0 - skinMask) * (1.0 - smoothstep(0.015, 0.045, absDetail)) * 0.22;
                float baseLuma = mix(srcLuma, blurLuma, bgLumaDenoise);
                outColor = clamp(vec3(baseLuma) + cleanChroma, 0.0, 1.0);

                // 2) True Frequency Separation inside facial skin (exact lerp — no double-add bug!)
                if (uSmooth > 0.01 && skinMask > 0.01) {
                    float colorDist = length(diffVec);
                    float sigma = 0.075 + uSmooth * 0.105;
                    float rangeW = exp(-(colorDist * colorDist) / (2.0 * sigma * sigma));
                    float contourGuard = smoothstep(0.10, 0.26, srcLuma);
                    float edgeReject = 1.0 - smoothstep(0.075, 0.18, absDetail);
                    float baseW = clamp(skinMask * rangeW * edgeReject * (0.55 + 0.45 * contourGuard), 0.0, 1.0);

                    // Low-frequency chroma evening (evens blotches & redness clearly)
                    float chromaMix = clamp(baseW * (0.28 + uSmooth * 0.56), 0.0, 0.82);
                    vec3 evenChroma = mix(cleanChroma, blurChroma, chromaMix);

                    // Target high-frequency authentic pores via soft-knee coring (ZERO fake grain!)
                    float poreKeep = clamp(0.56 - uSmooth * 0.36, 0.18, 0.58);
                    float noiseFloor = smoothstep(0.003, 0.012, absDetail);
                    float blemishDamp = 1.0 - smoothstep(0.032, 0.080, absDetail) * (0.72 * uSmooth);
                    float targetPore = clamp(detailY * noiseFloor * blemishDamp * poreKeep, -0.032, 0.032);

                    // Blend cleanly from raw luma -> (smooth base + natural pores)
                    float smoothBlend = clamp(baseW * (0.35 + uSmooth * 0.62), 0.0, 0.88);
                    float finalY = mix(srcLuma, blurLuma + targetPore, smoothBlend);

                    vec3 realSkin = clamp(vec3(finalY) + evenChroma, 0.0, 1.0);

                    // Local redness tamer (calms red spots gently vs surrounding skin)
                    float excessRed = max((src.r - src.g) - (blur.r - blur.g) - 0.012, 0.0);
                    realSkin.r -= excessRed * 0.60 * baseW * uSmooth;

                    outColor = clamp(realSkin, 0.0, 1.0);
                }

                // 3) Edge-gated micro-clarity (crisp eyes, brows, hair; NEVER amplifies flat wall noise!)
                if (uClarity > 0.01 && skinMask < 0.42) {
                    float nonSkinW = clamp(1.0 - skinMask * 2.4, 0.0, 1.0);
                    float edgeGate = smoothstep(0.018, 0.048, absDetail) * (1.0 - smoothstep(0.11, 0.24, absDetail));
                    vec3 detail = clamp(diffVec, vec3(-0.048), vec3(0.048));
                    outColor += detail * (uClarity * 0.40 * nonSkinW * edgeGate);
                }
            }

            // 4) Visible midtone radiance lift (polynomial bell — zero pow(0,x) UB on mobile GPUs!)
            if (uBrighten > 0.01 && skinMask > 0.01) {
                float yOut = clamp(dot(outColor, W_LUMA), 0.0, 1.0);
                float m = clamp(4.0 * yOut * (1.0 - yOut), 0.0, 1.0);
                float midBell = m * (0.45 + 0.55 * m);
                outColor += vec3(uBrighten * 0.140 * midBell * skinMask);
            }

            // 5) Soft Luminous Radiance Glow (visible live bloom on Glowing / Korea Soft presets!)
            if (uBrighten > 0.12 && uSmooth > 0.25 && skinMask > 0.02) {
                float glowMask = smoothstep(0.28, 0.76, blurLumaRef) * skinMask;
                float glowStrength = uBrighten * uSmooth * 0.18 * glowMask;
                vec3 screened = 1.0 - (1.0 - clamp(outColor, 0.0, 1.0)) * (1.0 - vec3(glowStrength));
                outColor = mix(outColor, screened, 0.85);
            }

            // 6) Soft-knee T-zone highlight roll-off (controls forehead/nose oil glare naturally)
            if (uDeShine > 0.01 && skinMask > 0.10) {
                float yOut = dot(outColor, W_LUMA);
                if (yOut > 0.68) {
                    float excess = yOut - 0.68;
                    float compressed = excess / (1.0 + excess * (2.2 * uDeShine));
                    float targetY = 0.68 + compressed;
                    float rollAmt = (yOut - targetY) * skinMask * (0.40 + 0.55 * uDeShine);
                    outColor -= vec3(rollAmt);
                }
            }

            // 7) Subtle balanced healthy warmth on skin only
            if (uWarmth > 0.01 && skinMask > 0.01) {
                outColor += vec3(0.026, 0.009, -0.010) * (uWarmth * skinMask);
            }

            // 8) White-balance temperature shift
            if (abs(uTemperature) > 0.01) {
                outColor += vec3(uTemperature * 0.048, uTemperature * 0.008, -uTemperature * 0.054);
            }

            // 9) Photographic S-curve keeps hair/eyes/brows deep black & 3D contours crisp
            float sCurveAmt = clamp(0.042 + uSmooth * 0.036 + uBrighten * 0.020, 0.0, 0.11);
            outColor = applySoftSCurve(outColor, sCurveAmt);

            gl_FragColor = vec4(clamp(outColor, 0.0, 1.0), 1.0);
        }
    """
}
