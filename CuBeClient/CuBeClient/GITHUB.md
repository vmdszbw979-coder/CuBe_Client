# Build with GitHub

1. Create an empty repository on github.com (private is fine).
2. In this folder: `git init && git add . && git commit -m "CuBe Client" && git branch -M main && git remote add origin <your repo url> && git push -u origin main`
3. Open the "Actions" tab. The "build" workflow runs the logic tests, then `gradle build`.
4. Failed? Open the run, copy the red error lines and send them to Claude.
5. Success? Download the artifact "cube-client": the jar goes into `.minecraft/mods/` with Fabric Loader and Fabric API.

The workflow uses the latest Gradle because the project has no wrapper yet. After the first success, run `gradle wrapper` locally and commit the wrapper.
