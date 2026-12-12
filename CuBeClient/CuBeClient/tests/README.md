# Logic tests (no Minecraft needed)

Needs JDK 21 and a Gson jar (it is in your Gradle cache after the first build).

    GSON=/path/to/gson.jar tests/run.sh

Each suite must end with `ALL PASSED`. These cover only the pure-Java logic (modules, settings,
profiles, colours, animations maths, cosmetics store, creator signatures, Spotify/Discord/streamer helpers),
not rendering or Minecraft hooks.
