# 0032. Screenshots are compared in one Linux image

**Status:** Accepted, 18 December 2026

**Chosen:** the screenshots of the design page are made and compared only inside the Docker image `mcr.microsoft.com/playwright:v1.65.2-noble`. On a laptop, `pnpm visual` starts that image. In the pipeline, the job `looks` runs inside it.

**Why:** Windows, Mac and Linux draw letters a little differently. A screenshot from Windows differs from one from Linux in hundreds of pixels, with no mistake in our code. With one image, the same code gives the same pixels everywhere.

**Also considered:** a higher tolerance, so small differences pass.

**Why not:** a tolerance that hides font differences also hides a button that moved two pixels.

**Also considered:** a paid service that keeps and compares screenshots.

**Why not:** it costs money, and we have only a few pages.

**The price:** the first run downloads about 2 GB. Packages and the build stay in Docker volumes, so later runs are quick and the Windows files in the folder are not touched.
