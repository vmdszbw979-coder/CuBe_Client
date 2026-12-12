package dev.cube.client;
public final class CubeClient {
  public static final org.slf4j.Logger LOGGER = new org.slf4j.Logger() {
    public void error(String m, Object a) { System.out.println("LOG " + m); }
    public void error(String m, Object a, Object b) { System.out.println("LOG " + m); }
  };
}
