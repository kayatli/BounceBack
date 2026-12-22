package org.accessible.bounceback;

// Known services on the test phone. The app discovers readers through Android.
final class TestReaders {
    private TestReaders() {}
    static final String BACK="fyi.quin.backtalk/com.google.android.marvin.talkback.TalkBackService";
    static final String GOOGLE="com.google.android.marvin.talkback/.TalkBackService";
    static final String SAND="io.github.aaron_gh.sandfly/com.google.android.marvin.talkback.TalkBackService";
}
