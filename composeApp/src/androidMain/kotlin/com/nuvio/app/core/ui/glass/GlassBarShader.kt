package com.nuvio.app.core.ui.glass

internal const val GlassBarShader = """
uniform shader backdrop;
uniform float2 resolution;
uniform float density;
uniform float outset;
uniform float cornerRadius;
uniform float4 shape1;
uniform float4 shape2;
uniform float radius2;
uniform float blendK;
uniform float specStrength;
uniform float adaptiveTint;
uniform float4 tintColor;
uniform float dimAmount;
uniform float satFactor;
uniform float isLightMode;
uniform float refractionStrength;
uniform float glassStrength;
uniform float4 contact;

float sdRoundedBox(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + r;
    return length(max(q, float2(0.0))) + min(max(q.x, q.y), 0.0) - r;
}

float sminPoly(float a, float b, float k) {
    float h = clamp(0.5 + 0.5 * (b - a) / k, 0.0, 1.0);
    return mix(b, a, h) - k * h * (1.0 - h);
}

// Circular sag measured from the inside of the boundary (LiquidDroid lens.wgsl).
float rolloff(float distance, float height) {
    float v = 1.0 - clamp(distance / max(0.0001, height), 0.0, 1.0);
    return (v * v) / (1.0 + sqrt(max(0.0, 1.0 - v * v)));
}

// Compact transmitted edge gloss over an antialiased silhouette (LiquidDroid lens.wgsl).
float edgeGloss(float depth, float vertical, float pixel) {
    if (depth >= 8.0) { return 0.0; }
    float fall = clamp(0.5 + (1.0 - depth) / pixel, 0.0, 1.0);
    float direct = (depth < 1.0) ? fall * (1.0 - 0.75 * max(0.0, depth)) : 0.0;
    float key = direct * clamp((vertical - 0.173648) / 0.826352, 0.0, 1.0);
    float diffuse = clamp((vertical - 0.615661) / 0.384339, 0.0, 1.0) * clamp(1.0 - depth * 0.125, 0.0, 1.0);
    return min(1.0, key + diffuse / (1.0 + 11.333333 * (1.0 - diffuse)));
}

float lensSDF(float2 p, float2 viewSize) {
    float2 b1;
    float2 c1;
    float r1;
    if (shape1.z > 0.5) {
        c1 = shape1.xy;
        b1 = shape1.zw;
        r1 = clamp(cornerRadius > 0.0 ? cornerRadius : b1.y, 1.0, min(b1.x, b1.y));
    } else {
        b1 = viewSize * 0.5;
        c1 = b1;
        r1 = clamp(cornerRadius > 0.0 ? cornerRadius : b1.y, 1.0, min(b1.x, b1.y));
    }
    float d = sdRoundedBox(p - c1, b1, r1);
    if (shape2.z > 0.5) {
        float r2 = clamp(radius2 > 0.0 ? radius2 : shape2.w, 1.0, min(shape2.z, shape2.w));
        float d2 = sdRoundedBox(p - shape2.xy, shape2.zw, r2);
        d = (blendK > 0.5) ? sminPoly(d, d2, blendK) : min(d, d2);
    }
    return d;
}

half4 main(float2 coord) {
    float2 p = coord - float2(outset, outset);
    float2 viewSize = max(resolution - float2(outset * 2.0, outset * 2.0), float2(1.0));

    float d = lensSDF(p, viewSize);

    // 1.5px SDF anti-aliased coverage
    float cov = clamp(0.5 - d / 1.5, 0.0, 1.0);
    if (cov <= 0.004) {
        return half4(0.0);
    }

    // Screen-space outward normal via SDF finite difference
    float2 n = float2(
        lensSDF(p + float2(1.0, 0.0), viewSize) - lensSDF(p - float2(1.0, 0.0), viewSize),
        lensSDF(p + float2(0.0, 1.0), viewSize) - lensSDF(p - float2(0.0, 1.0), viewSize)
    );
    float nLen = length(n);
    n = nLen > 0.0001 ? n / nLen : float2(0.0, -1.0);

    // Optical bevel & circular-sag lens profile scaled by refractionStrength
    float activeHeight = (shape1.z > 0.5) ? (shape1.w * 2.0) : viewSize.y;
    float shortSide = min(viewSize.x, activeHeight);
    float bevel = clamp(shortSide * 0.30, 8.0 * density, 26.0 * density);
    float t = clamp(-d / max(bevel, 1.0), 0.0, 1.0);
    float t2 = t * t;
    float slope = rolloff(-d, bevel);

    // Gaussian contact illumination under active touch/drag (LiquidDroid lens.wgsl)
    float spot = 0.0;
    float front = 0.0;
    if (contact.z > 0.001) {
        float2 delta = (contact.xy - p) / max(density, 1.0);
        float halfShortDp = (shortSide * 0.5) / max(density, 1.0);
        float reach = max(0.5, min(1.5 * halfShortDp, 80.0) * (1.0 + 3.0 * contact.w));
        float d2 = dot(delta, delta) / (reach * reach);
        float weight = exp2(-0.564 * d2) * (1.0 - smoothstep(3.5, 5.0, d2));
        spot = contact.z * weight;
        front = spot * clamp(0.5 - dot(n, delta) / reach, 0.0, 1.0);
    }

    // Non-folding monotonic refraction cap (monoCap) + inward sampling (-1.0)
    float monoCap = bevel * 0.24;
    float refr = min(shortSide * 0.35, monoCap) * clamp(refractionStrength, 0.0, 1.5);
    float2 offset = n * (-slope * refr * (1.0 + front * 0.17));

    // Fast 3-channel chromatic dispersion along normal
    float dispersion = 0.14 * clamp(refractionStrength, 0.0, 1.5);
    float2 lo = float2(1.0, 1.0);
    float2 hi = max(resolution - float2(1.0, 1.0), lo);
    float2 cR = clamp(coord + offset * (1.0 - dispersion * slope), lo, hi);
    float2 cG = clamp(coord + offset, lo, hi);
    float2 cB = clamp(coord + offset * (1.0 + dispersion * slope), lo, hi);

    float3 col = float3(
        backdrop.eval(cR).r,
        backdrop.eval(cG).g,
        backdrop.eval(cB).b
    );

    // Luminance-preserving color grading (grade luma separately from chroma so dark glass
    // compresses bright highlights without draining color, inspired by LiquidDroid lens.wgsl)
    float lum = dot(col, float3(0.2126, 0.7152, 0.0722));
    float3 chroma = col - float3(lum);
    float effectiveSat = mix(1.0, satFactor, clamp(glassStrength, 0.0, 1.0));
    float satAmount = effectiveSat;
    if (effectiveSat > 1.0) {
        float satNow = max(col.r, max(col.g, col.b)) - min(col.r, min(col.g, col.b));
        float room = 1.0 - smoothstep(0.2, 0.85, satNow);
        float hl = 1.0 - smoothstep(0.75, 0.98, lum);
        satAmount = 1.0 + (effectiveSat - 1.0) * mix(0.3, 1.0, room * hl);
    }

    float isClear = 1.0 - step(0.5, adaptiveTint);
    float dark = 1.0 - step(0.5, isLightMode);
    if (adaptiveTint > 0.5) {
        if (isLightMode > 0.5) {
            float lumaGraded = 0.52 * clamp(glassStrength, 0.2, 1.0) + lum * mix(1.0, 0.504, clamp(glassStrength, 0.2, 1.0));
            col = clamp(float3(lumaGraded) + chroma * (0.96 * satAmount), float3(0.0), float3(1.0));
            col = mix(col, float3(0.97, 0.985, 1.0), 0.14 * clamp(glassStrength, 0.2, 1.0));
        } else {
            float reduction = lum * 0.45 * clamp(glassStrength, 0.2, 1.0);
            float gain = 1.0 - reduction;
            float black = 0.125 * clamp(glassStrength, 0.2, 1.0);
            float darkSat = gain * (1.22 + 0.35 * reduction) * satAmount;
            col = clamp(float3(black + lum * gain) + chroma * darkSat, float3(0.0), float3(1.0));
        }
    } else {
        float3 graded = clamp(float3(lum) + chroma * (1.06 * satAmount), float3(0.0), float3(1.0));
        col = mix(graded, tintColor.rgb, tintColor.a * clamp(glassStrength, 0.2, 1.0));
    }
    col = col * (1.0 - clamp(dimAmount, 0.0, 0.88));

    // Subtle clear-glass top Fresnel sheen so the navbar remains distinguishable even at 0% strength/opacity
    float fresnelRim = clamp(1.0 - (-d) / max(bevel * 0.55, 1.0), 0.0, 1.0);
    float topSheen = clamp(-n.y * 0.5 + 0.5, 0.0, 1.0) * 0.055;
    col = clamp(col + float3(topSheen + fresnelRim * 0.04), float3(0.0), float3(1.0));

    // Transmitted edge gloss + directional specular rim lighting (LiquidDroid lens.wgsl)
    float pixelDp = 1.0 / max(density, 1.0);
    float edgeDepthDp = max(0.0, -d / max(density, 1.0));
    float reflection = edgeGloss(edgeDepthDp, abs(n.y), pixelDp);
    float effectiveSpec = max(specStrength, 0.34);
    float strengthScale = 0.48 + 0.52 * clamp(glassStrength, 0.0, 1.0);

    float3 exposed = col * mix(0.912, 1.267, isClear) + float3(mix(0.147, 0.20, isClear));
    col = mix(col, exposed, reflection * clamp(effectiveSpec * 0.65 * strengthScale, 0.0, 1.0));

    // Contact specular dodge under active touch
    float lit = clamp(spot * 0.14 + front * (0.29 * t2 * t2 + 0.23 * reflection), 0.0, 1.0);
    if (lit > 0.001) {
        float3 sat = col - float3(dot(col, float3(0.2126, 0.7152, 0.0722)));
        float height = mix(0.40, 0.75, dark);
        float dodgeGain = 1.0 / (1.0 - mix(height, 0.70, isClear));
        float3 dodge = clamp((col + 0.5 * sat) * dodgeGain, float3(0.0), float3(1.2));
        col = mix(col, dodge, lit) + 0.035 * spot * (sat + float3(0.5));
    }

    float2 lightDir = normalize(float2(-0.6, -0.8));
    float facing = dot(n, -lightDir);
    float lobeF = pow(max(facing, 0.0), 4.5);
    float lobeB = pow(max(-facing, 0.0), 4.5);

    float bandW = clamp(bevel * 0.3, 2.0 * density, 6.0 * density);
    float glowIn = clamp((-d - 1.0 * density) / (2.0 * density), 0.0, 1.0);
    float glow = glowIn * pow(clamp(1.0 - (-d - 3.0 * density) / bandW, 0.0, 1.0), 1.5) * cov;
    float hair = clamp(1.0 - abs(d + 1.0 * density) / (2.0 * density), 0.0, 1.0) * cov;
    float baseRim = hair * 0.22;
    float spec = (baseRim + hair * 0.68 * (lobeF + lobeB) + glow * 0.18 * lobeF) * effectiveSpec * strengthScale;

    if (isLightMode > 0.5 && adaptiveTint > 0.5) {
        float edgeShade = hair * (1.0 - max(lobeF, lobeB)) * 0.09 * effectiveSpec;
        col = clamp(col - float3(edgeShade) + float3(spec), float3(0.0), float3(1.0));
    } else {
        col = clamp(col + float3(spec), float3(0.0), float3(1.0));
    }

    return half4(half3(col * cov), half(cov));
}
"""

internal const val ActiveLensShader = """
uniform shader content;
uniform float2 resolution;
uniform float density;
uniform float4 lensRect;
uniform float cornerRadius;
uniform float liftAmount;
uniform float travelSpeed;
uniform float refractionStrength;
uniform float specStrength;
uniform float4 glowColor;
uniform float isLightMode;
uniform float4 contact;

float sdLensBox(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + r;
    return length(max(q, float2(0.0))) + min(max(q.x, q.y), 0.0) - r;
}

float activeRolloff(float distance, float height) {
    float v = 1.0 - clamp(distance / max(0.0001, height), 0.0, 1.0);
    return (v * v) / (1.0 + sqrt(max(0.0, 1.0 - v * v)));
}

float activeEdgeGloss(float depth, float vertical, float pixel) {
    if (depth >= 8.0) { return 0.0; }
    float fall = clamp(0.5 + (1.0 - depth) / pixel, 0.0, 1.0);
    float direct = (depth < 1.0) ? fall * (1.0 - 0.75 * max(0.0, depth)) : 0.0;
    float key = direct * clamp((vertical - 0.173648) / 0.826352, 0.0, 1.0);
    float diffuse = clamp((vertical - 0.615661) / 0.384339, 0.0, 1.0) * clamp(1.0 - depth * 0.125, 0.0, 1.0);
    return min(1.0, key + diffuse / (1.0 + 11.333333 * (1.0 - diffuse)));
}

half4 main(float2 coord) {
    half4 base = content.eval(coord);
    if (lensRect.z <= 1.0 || lensRect.w <= 1.0) {
        return base;
    }

    float r = clamp(cornerRadius, 1.0, min(lensRect.z, lensRect.w));
    float d = sdLensBox(coord - lensRect.xy, lensRect.zw, r);

    // Subtle elevation halo just outside the lifted active lens (premultiplied SrcOver)
    if (d > 0.0) {
        float halo = clamp(1.0 - d / (5.5 * density), 0.0, 1.0) * liftAmount;
        half haloA = half(halo * 0.16 * glowColor.a);
        half3 haloPremul = half3(glowColor.rgb) * haloA;
        half3 outRgb = haloPremul + base.rgb * (half(1.0) - haloA);
        half outAlpha = haloA + base.a * (half(1.0) - haloA);
        return half4(clamp(outRgb, half3(0.0), half3(outAlpha)), clamp(outAlpha, half(0.0), half(1.0)));
    }

    float cov = clamp(0.5 - d / 1.5, 0.0, 1.0);
    float2 n = float2(
        sdLensBox(coord + float2(1.0, 0.0) - lensRect.xy, lensRect.zw, r) -
            sdLensBox(coord - float2(1.0, 0.0) - lensRect.xy, lensRect.zw, r),
        sdLensBox(coord + float2(0.0, 1.0) - lensRect.xy, lensRect.zw, r) -
            sdLensBox(coord - float2(0.0, 1.0) - lensRect.xy, lensRect.zw, r)
    );
    float nLen = length(n);
    n = nLen > 0.0001 ? n / nLen : float2(0.0, -1.0);

    float shortSide = min(lensRect.z, lensRect.w) * 2.0;
    float bevel = clamp(shortSide * (0.28 + 0.16 * liftAmount), 8.0 * density, 26.0 * density);
    float t = clamp(-d / max(bevel, 1.0), 0.0, 1.0);
    float t2 = t * t;
    float slope = activeRolloff(-d, bevel);

    // Gaussian contact illumination under active touch/drag
    float spot = 0.0;
    float front = 0.0;
    if (contact.z > 0.001) {
        float2 delta = (contact.xy - coord) / max(density, 1.0);
        float halfShortDp = (shortSide * 0.5) / max(density, 1.0);
        float reach = max(0.5, min(1.5 * halfShortDp, 80.0) * (1.0 + 3.0 * contact.w));
        float d2 = dot(delta, delta) / (reach * reach);
        float weight = exp2(-0.564 * d2) * (1.0 - smoothstep(3.5, 5.0, d2));
        spot = contact.z * weight;
        front = spot * clamp(0.5 - dot(n, delta) / reach, 0.0, 1.0);
    }

    // Convex water-droplet magnification + circular-sag rim warp
    float2 rel = coord - lensRect.xy;
    float magStrength = 0.28 + 0.72 * liftAmount;
    float magFactor = 1.0 - (0.095 * magStrength * (0.35 + 0.65 * t));
    float2 magCoord = lensRect.xy + rel * magFactor;
    float refr = min(shortSide * 0.28, bevel * 0.24) * clamp(refractionStrength, 0.0, 1.5) * (0.28 + 0.72 * liftAmount);
    float2 offset = n * (-slope * refr * (1.0 + front * 0.17));

    // Subtle optical RGB dispersion along the curved glass edge (clean, no neon fringe)
    float disp = (0.05 + 0.09 * liftAmount) * clamp(refractionStrength, 0.0, 1.5);
    float2 lo = float2(1.0, 1.0);
    float2 hi = max(resolution - float2(1.0, 1.0), lo);
    float2 cR = clamp(magCoord + offset * (1.0 - disp * slope), lo, hi);
    float2 cG = clamp(magCoord + offset, lo, hi);
    float2 cB = clamp(magCoord + offset * (1.0 + disp * slope), lo, hi);

    half4 sR = content.eval(cR);
    half4 sG = content.eval(cG);
    half4 sB = content.eval(cB);
    half3 refracted = half3(
        sR.a > half(0.001) ? clamp(sR.r / sR.a, half(0.0), half(1.0)) : half(0.0),
        sG.a > half(0.001) ? clamp(sG.g / sG.a, half(0.0), half(1.0)) : half(0.0),
        sB.a > half(0.001) ? clamp(sB.b / sB.a, half(0.0), half(1.0)) : half(0.0)
    );
    half alpha = max(max(sR.a, sG.a), sB.a);

    // Clean optical glass brightness & vibrancy inside the lens
    float lumR = dot(float3(refracted), float3(0.2126, 0.7152, 0.0722));
    refracted = clamp(mix(half3(half(lumR)), refracted, half(1.08 + 0.10 * liftAmount)) * half(1.04 + 0.05 * liftAmount), half3(0.0), half3(1.0));

    // Transmitted edge gloss + directional optical specular rim
    float pixelDp = 1.0 / max(density, 1.0);
    float edgeDepthDp = max(0.0, -d / max(density, 1.0));
    float reflection = activeEdgeGloss(edgeDepthDp, abs(n.y), pixelDp);

    float2 lightDir = normalize(float2(-0.40 - 0.30 * travelSpeed, -0.88));
    float facing = dot(n, -lightDir);
    float lobeF = pow(max(facing, 0.0), 3.6);
    float lobeB = pow(max(-facing, 0.0), 3.6);
    float hair = clamp(1.0 - abs(d + 1.0 * density) / (2.0 * density), 0.0, 1.0) * cov;
    float innerRim = clamp(1.0 - (-d) / (4.0 * density), 0.0, 1.0) * cov;
    float effSpec = max(specStrength, 0.38);
    float spec = (hair * (0.22 + 0.64 * (lobeF + lobeB * 0.80)) + innerRim * 0.16 * lobeF) *
        effSpec * (0.50 + 0.50 * liftAmount);

    // Top-center convex water dome specular highlight
    float2 domeDelta = float2(rel.x / max(lensRect.z, 1.0), (rel.y + lensRect.w * 0.48) / max(lensRect.w * 0.72, 1.0));
    float dome = exp(-dot(domeDelta, domeDelta) * 2.6) * (0.07 + 0.12 * liftAmount) * cov;

    // Pure clean white/silver optical glass rim matching reference fluid lens
    half3 rimColor = half3(0.98, 0.99, 1.0);

    // Frosted optical glass body tint + transmitted edge gloss + contact dodge
    half bodyBoost = half((0.06 + 0.06 * liftAmount) * (1.0 - 0.35 * t));
    half3 glassBody = mix(refracted, isLightMode > 0.5 ? half3(1.0) : half3(0.94, 0.96, 1.0), bodyBoost);
    half3 exposed = glassBody * half(1.267) + half3(half(0.20));
    glassBody = mix(glassBody, exposed, half(reflection * clamp(effSpec * 0.55 * (0.50 + 0.50 * liftAmount), 0.0, 1.0)));

    float lit = clamp(spot * 0.14 + front * (0.29 * t2 * t2 + 0.23 * reflection), 0.0, 1.0);
    if (lit > 0.001) {
        float3 g3 = float3(glassBody);
        float3 sat = g3 - float3(dot(g3, float3(0.2126, 0.7152, 0.0722)));
        float dodgeGain = 1.0 / (1.0 - 0.70);
        float3 dodge = clamp((g3 + 0.5 * sat) * dodgeGain, float3(0.0), float3(1.2));
        glassBody = half3(mix(g3, dodge, lit) + 0.035 * spot * (sat + float3(0.5)));
    }

    half3 finalRgb = clamp(glassBody + half3(half(dome)) + rimColor * half(spec), half3(0.0), half3(1.0));
    half outA = max(alpha, half(clamp(cov * (0.12 + 0.10 * liftAmount) + spec + dome + lit * 0.12, 0.0, 1.0)));

    return half4(finalRgb * outA, outA);
}
"""
