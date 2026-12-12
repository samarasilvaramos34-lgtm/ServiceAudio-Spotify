package com.example.spotifysamy;

import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.Bundle;
import android.os.IBinder;
import android.content.Intent;
import android.os.IBinder;

import androidx.activity.EdgeToEdge;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.NotificationCompat;


public class AudioService extends Service {

    public static final String ACTION_START = "ACTION_START";
    public static final String ACTION_STOP = "ACTION_STOP";
    public static final String EXTRA_AUDIO_RES = "EXTRA_AUDIO_RES";
    public static final String EXTRA_AUDIO_TITULO = "EXTRA_AUDIO_TITULO";

    private static final String CHANNEL_ID = "canal_aulas_audio";
    private static final int NOTIFICATION_ID = 101;

    // Variáveis estáticas para permitir consulta direta e rápida pela Activity
    private static MediaPlayer mediaPlayer;
    private static boolean isPlaying = false;
    private static String tituloAtual = "";
    @Override
    public void onCreate() {
        super.onCreate();
        criarCanalNotificacao();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && intent.getAction() != null) {
            String action = intent.getAction();
            if (ACTION_START.equals(action)) {
                int audioResId = intent.getIntExtra(EXTRA_AUDIO_RES, -1);
                String titulo = intent.getStringExtra(EXTRA_AUDIO_TITULO);
                iniciarReproducao(audioResId, titulo);
            } else if (ACTION_STOP.equals(action)) {
                encerrarService();
            }
        }
        return START_NOT_STICKY;
    }
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
    @SuppressLint("ForegroundServiceType")
    private void iniciarReproducao(int audioResId, String titulo) {
        if (audioResId == -1)
            return;

        liberarMediaPlayer();

        tituloAtual = titulo != null ? titulo : "Aula em áudio";
        mediaPlayer = MediaPlayer.create(this, audioResId);

        if (mediaPlayer != null) {
            // Requisito 6: Concluir automaticamente ao término da gravação
            mediaPlayer.setOnCompletionListener(mp -> encerrarService());

            mediaPlayer.start();
            isPlaying = true;

            // Inicia em primeiro plano com a notificação identificando a aula
            Notification notification = criarNotificacao(tituloAtual);
            startForeground(NOTIFICATION_ID, notification);
        }
    }



    private void encerrarService() {
        liberarMediaPlayer();
        isPlaying = false;
        tituloAtual = "";
        stopForeground(true);
        stopSelf();
    }

    private void liberarMediaPlayer() {
        if (mediaPlayer != null) {
            if (mediaPlayer.isPlaying()) {
                mediaPlayer.stop();
            }
            mediaPlayer.release();
            mediaPlayer = null;
        }
    }

    private Notification criarNotificacao(String tituloAula) {
        // Intent para reabrir a MainActivity ao tocar na notificação
        Intent openAppIntent = new Intent(this, MainActivity.class);
        openAppIntent.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);

        PendingIntent pendingIntent = PendingIntent.getActivity(
                this,
                0,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("Aulas em áudio")
                .setContentText("Reproduzindo: " + tituloAula)
                .setSmallIcon(android.R.drawable.ic_media_play)
                .setContentIntent(pendingIntent)
                .setOngoing(true) // Impede que o usuário deslize e apague enquanto toca
                .setOnlyAlertOnce(true)
                .build();
    }

    private void criarCanalNotificacao() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Reprodução de Aulas",
                    NotificationManager.IMPORTANCE_LOW // IMPORTANCE_LOW evita som de alerta ao iniciar
            );
            channel.setDescription("Notificação exibida durante a reprodução das aulas");
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    @Override
    public void onDestroy() {
        liberarMediaPlayer();
        isPlaying = false;
        tituloAtual = "";
        super.onDestroy();
    }



    public static boolean isAulaEmAndamento() {
        return isPlaying && mediaPlayer != null && mediaPlayer.isPlaying();
    }

    public static String getTituloAtual() {
        return tituloAtual;
    }

    public static int getPosicaoAtualMs() {
        if (isAulaEmAndamento()) {
            return mediaPlayer.getCurrentPosition();
        }
        return 0;
    }

    public static int getDuracaoTotalMs() {
        if (isAulaEmAndamento()) {
            return mediaPlayer.getDuration();
        }
        return 0;
    }
}