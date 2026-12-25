package com.chayonroy.BadmintonTab;

import android.content.Context;
import android.media.MediaPlayer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class SoundManager {
    private final Context context;
    private final List<Integer> soundQueue = new ArrayList<>();
    private MediaPlayer currentPlayer;
    private MediaPlayer nextPlayer;
    private boolean isPlaying = false;
    private int playbackSession = 0;

    public SoundManager(Context context) {
        this.context = context.getApplicationContext();
    }

    public void playSequence(List<Integer> resourceIds) {
        if (resourceIds == null || resourceIds.isEmpty()) {
            return;
        }
        soundQueue.addAll(resourceIds);
        if (!isPlaying) {
            startPlayback();
        } else if (nextPlayer == null && currentPlayer != null) {
            prepareNextPlayer(playbackSession);
        }
    }

    public void playSequence(Integer... resourceIds) {
        playSequence(Arrays.asList(resourceIds));
    }

    public void playSound(int resourceId) {
        stopAndReset();
        playSequence(resourceId);
    }

    private void startPlayback() {
        if (soundQueue.isEmpty()) {
            isPlaying = false;
            return;
        }

        final int session = ++playbackSession;
        currentPlayer = createNextAvailablePlayer();
        if (currentPlayer == null) {
            isPlaying = false;
            return;
        }

        isPlaying = true;
        attachCompletionListener(currentPlayer, session);
        prepareNextPlayer(session);
        currentPlayer.start();
    }

    private void prepareNextPlayer(int session) {
        if (session != playbackSession || currentPlayer == null || nextPlayer != null || soundQueue.isEmpty()) {
            return;
        }

        nextPlayer = createNextAvailablePlayer();
        if (nextPlayer == null) {
            return;
        }

        attachCompletionListener(nextPlayer, session);
        try {
            currentPlayer.setNextMediaPlayer(nextPlayer);
        } catch (IllegalStateException | IllegalArgumentException ignored) {
            // Fall back to starting nextPlayer in onCompletion if device rejects gapless chaining.
        }
    }

    private void attachCompletionListener(MediaPlayer player, int session) {
        player.setOnCompletionListener(mp -> onClipCompleted(mp, session));
    }

    private void onClipCompleted(MediaPlayer completedPlayer, int session) {
        if (session != playbackSession) {
            safeRelease(completedPlayer);
            return;
        }

        safeRelease(completedPlayer);
        if (completedPlayer == currentPlayer) {
            currentPlayer = null;
        }

        if (nextPlayer != null) {
            currentPlayer = nextPlayer;
            nextPlayer = null;
            prepareNextPlayer(session);
            // If setNextMediaPlayer already started it, start() is skipped to avoid IllegalStateException.
            try {
                if (!currentPlayer.isPlaying()) {
                    currentPlayer.start();
                }
            } catch (IllegalStateException ignored) {
                startPlayback();
            }
        } else if (!soundQueue.isEmpty()) {
            startPlayback();
        } else {
            isPlaying = false;
        }
    }

    private MediaPlayer createNextAvailablePlayer() {
        while (!soundQueue.isEmpty()) {
            int resId = soundQueue.remove(0);
            MediaPlayer player = MediaPlayer.create(context, resId);
            if (player != null) {
                return player;
            }
        }
        return null;
    }

    public void playScoreSequence(int serverScore, int serverNumber, int receiverScore, boolean isServiceOver, boolean isSetPoint) {
        stopAndReset();

        List<Integer> seq = new ArrayList<>();

        if (isServiceOver) {
            seq.add(R.raw.service_over);
        }

        int resServer = getScoreSound(serverScore);
        if (resServer != -1) {
            seq.add(resServer);
        }

        if (serverNumber == 1) {
            seq.add(R.raw.one);
        } else if (serverNumber == 2) {
            seq.add(R.raw.two);
        }

        int resReceiver = getScoreSound(receiverScore);
        if (resReceiver != -1) {
            seq.add(resReceiver);
        }

        if (isSetPoint) {
            seq.add(R.raw.set_point);
        }

        playSequence(seq);
    }

    public void playScoreSequence(int serverScore, int receiverScore, boolean isServiceOver, boolean isSetPoint) {
        playScoreSequence(serverScore, 0, receiverScore, isServiceOver, isSetPoint);
    }

    public void playScoreSequence(int serverScore, int receiverScore) {
        playScoreSequence(serverScore, 0, receiverScore, false, false);
    }

    private int getScoreSound(int score) {
        switch (score) {
            case 0: return R.raw.zero;
            case 1: return R.raw.one;
            case 2: return R.raw.two;
            case 3: return R.raw.three;
            case 4: return R.raw.four;
            case 5: return R.raw.five;
            case 6: return R.raw.six;
            case 7: return R.raw.seven;
            case 8: return R.raw.eight;
            case 9: return R.raw.nine;
            case 10: return R.raw.ten;
            case 11: return R.raw.eleven;
            case 12: return R.raw.twelve;
            case 13: return R.raw.thirteen;
            case 14: return R.raw.fourteen;
            case 15: return R.raw.fifteen;
            case 16: return R.raw.sixteen;
            case 17: return R.raw.seventeen;
            case 18: return R.raw.eighteen;
            case 19: return R.raw.nineteen;
            case 20: return R.raw.twenty;
            case 21: return R.raw.twenty_one;
            case 22: return R.raw.twenty_two;
            case 23: return R.raw.twenty_three;
            case 24: return R.raw.twenty_four;
            case 25: return R.raw.twenty_five;
            case 26: return R.raw.twenty_six;
            case 27: return R.raw.twenty_seven;
            case 28: return R.raw.twenty_eight;
            case 29: return R.raw.twenty_nine;
            default: return -1;
        }
    }

    private void stopAndReset() {
        playbackSession++;
        soundQueue.clear();
        isPlaying = false;
        MediaPlayer cur = currentPlayer;
        MediaPlayer nxt = nextPlayer;
        currentPlayer = null;
        nextPlayer = null;
        safeRelease(cur);
        safeRelease(nxt);
    }

    private void safeRelease(MediaPlayer player) {
        if (player == null) {
            return;
        }
        try {
            player.setOnCompletionListener(null);
            if (player.isPlaying()) {
                player.stop();
            }
        } catch (IllegalStateException ignored) {
        } finally {
            player.release();
        }
    }

    public void release() {
        stopAndReset();
    }
}
