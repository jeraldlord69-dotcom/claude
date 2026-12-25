// Draws triangles: into a texture (which face is where), or to a picture the way the game lights things. gcc -O3 -march=native -ffast-math -shared -fPIC
#include <math.h>
#include <stdlib.h>
#define MIN(a,b) ((a)<(b)?(a):(b))
#define MAX(a,b) ((a)>(b)?(a):(b))
void unwrap(int n, const float *uv, const float *data, int k, int size, int *face, float *out) { // uv: n*4*2, data: n*4*k per corner
    for (int f = 0; f < n; f++) for (int t = 0; t < 2; t++) {
        int c[3] = {0, t + 1, t + 2}; const float *a = uv + (f * 4 + c[0]) * 2, *b = uv + (f * 4 + c[1]) * 2, *d = uv + (f * 4 + c[2]) * 2;
        float x0 = a[0] * size, y0 = a[1] * size, ux = b[0] * size - x0, uy = b[1] * size - y0, vx = d[0] * size - x0, vy = d[1] * size - y0, det = ux * vy - uy * vx; if (fabsf(det) < 1e-9f) continue;
        int X0 = MAX(0, (int) floorf(MIN(x0, MIN(x0 + ux, x0 + vx)))), X1 = MIN(size - 1, (int) ceilf(MAX(x0, MAX(x0 + ux, x0 + vx)))), Y0 = MAX(0, (int) floorf(MIN(y0, MIN(y0 + uy, y0 + vy)))), Y1 = MIN(size - 1, (int) ceilf(MAX(y0, MAX(y0 + uy, y0 + vy))));
        for (int y = Y0; y <= Y1; y++) for (int x = X0; x <= X1; x++) {
            float px = x + .5f - x0, py = y + .5f - y0, s = (px * vy - py * vx) / det, q = (py * ux - px * uy) / det; if (s < -1e-4f || q < -1e-4f || s + q > 1.0001f) continue;
            int i = y * size + x; face[i] = f; for (int j = 0; j < k; j++) { const float *D = data + (size_t) f * 4 * k; out[(size_t) i * k + j] = D[c[0] * k + j] * (1 - s - q) + D[c[1] * k + j] * s + D[c[2] * k + j] * q; }
        }
    }
}
static void soft(const float *tex, int S, float u, float v, float *o) {
    float x = u * S - .5f, y = v * S - .5f; int a = (int) floorf(x), b = (int) floorf(y); float fx = x - a, fy = y - b;
    #define T(i,j) (tex + (MIN(S-1,MAX(0,j)) * S + MIN(S-1,MAX(0,i))) * 4)
    const float *p = T(a,b), *q = T(a+1,b), *r = T(a,b+1), *s = T(a+1,b+1); for (int k = 0; k < 4; k++) o[k] = (p[k]*(1-fx)+q[k]*fx)*(1-fy)+(r[k]*(1-fx)+s[k]*fx)*fy;
}
void picture(int n, const float *at, const float *nor, const float *uv, const float *tex, int S, int W, int H, float *img, float *depth, int glow, float bright) { // at: screen x, y (down), depth towards you
    float l1[3] = {.2f, 1.f, -.7f}, l2[3] = {-.2f, 1.f, .7f}, L = sqrtf(1.53f); // the game's two lights
    for (int f = 0; f < n; f++) for (int t = 0; t < 2; t++) {
        int c[3] = {0, t + 1, t + 2}; const float *a = at + (f * 4 + c[0]) * 3, *b = at + (f * 4 + c[1]) * 3, *d = at + (f * 4 + c[2]) * 3; float ux = b[0]-a[0], uy = b[1]-a[1], vx = d[0]-a[0], vy = d[1]-a[1], det = ux*vy-uy*vx; if (fabsf(det) < 1e-9f) continue; if (det > 0 && !glow) continue;
        int X0 = MAX(0, (int) floorf(MIN(a[0], MIN(b[0], d[0])))), X1 = MIN(W-1, (int) ceilf(MAX(a[0], MAX(b[0], d[0])))), Y0 = MAX(0, (int) floorf(MIN(a[1], MIN(b[1], d[1])))), Y1 = MIN(H-1, (int) ceilf(MAX(a[1], MAX(b[1], d[1]))));
        for (int y = Y0; y <= Y1; y++) for (int x = X0; x <= X1; x++) {
            float px = x+.5f-a[0], py = y+.5f-a[1], s = (px*vy-py*vx)/det, q = (py*ux-px*uy)/det, w = 1-s-q; if (s < 0 || q < 0 || w < 0) continue; float z = a[2]*w+b[2]*s+d[2]*q; int i = y*W+x; if (glow ? z < depth[i]-.01f : z <= depth[i]) continue;
            const float *ua = uv+(f*4+c[0])*2, *ub = uv+(f*4+c[1])*2, *ud = uv+(f*4+c[2])*2; float o[4]; soft(tex, S, ua[0]*w+ub[0]*s+ud[0]*q, ua[1]*w+ub[1]*s+ud[1]*q, o); if (o[3] < (glow ? .01f : .1f)) continue; float k = 1;
            if (!glow) { const float *na = nor+(f*4+c[0])*3, *nb = nor+(f*4+c[1])*3, *nd = nor+(f*4+c[2])*3; float m[3], e = 0; for (int j = 0; j < 3; j++) { m[j] = na[j]*w+nb[j]*s+nd[j]*q; e += m[j]*m[j]; } e = 1/sqrtf(MAX(e,1e-9f)); float p1 = 0, p2 = 0; for (int j = 0; j < 3; j++) { p1 += m[j]*e*l1[j]/L; p2 += m[j]*e*l2[j]/L; } k = MIN(1.f, (MAX(0.f,p1)+MAX(0.f,p2))*.6f+.4f) * bright; depth[i] = z; }
            for (int j = 0; j < 3; j++) img[i*3+j] = glow ? img[i*3+j]*(1-o[3])+o[j]*o[3] : o[j]*k;
        }
    }
}
