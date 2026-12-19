package de.xletxzx.visuals;

/** Shared flag between NameBgMixin and NameBgStorageMixin (render thread only). */
public final class NameBgState {
    private NameBgState() {}
    public static boolean noBg;
    /** 26.x: the name tag Component of your own player in this frame (compared by identity). */
    public static Object selfTag;
}
