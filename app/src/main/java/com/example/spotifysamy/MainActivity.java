package com.example.spotifysamy;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AppCompatActivity;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.card.MaterialCardView;

import java.util.Locale;

public class MainActivity extends AppCompatActivity {
    private ConstraintLayout layoutSelecao, layoutPlayer;
    private MaterialCardView cardAula1, cardAula2;
    private RadioButton rbAula1, rbAula2;
    private TextView tvDuracaoAula1, tvDuracaoAula2;
    private TextView tvTituloAudio, tvTempo;
    private SeekBar seekBar;
    private Button btnReproduzir, btnEncerrar;
    

    // Dados das aulas (Altere os R.raw.* conforme os nomes dos seus arquivos)
    private final String TITULO_AULA_1 = "O que é um Service?";
    private final int RES_AULA_1 = R.raw.como_funcionam_os_broadcastreceivers_no_android;

    private final String TITULO_AULA_2 = "Notificações no Android";
    private final int RES_AULA_2 = R.raw.como_funcionam_os_services_no_android;

    private int aulaSelecionada = 1;

    // Handler para atualização periódica da interface
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable atualizadorProgresso;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        solicitarPermissaoNotificacao();
        inicializarComponentes();
        carregarDuracoesReaisDosAudios();
        configurarCliques();
        configurarAtualizadorDeProgresso();
    }

    private void solicitarPermissaoNotificacao() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(
                        this,
                        new String[]{Manifest.permission.POST_NOTIFICATIONS},
                        100
                );
            }
        }
    }

    private void inicializarComponentes() {
        layoutSelecao = findViewById(R.id.layoutSelecao);
        layoutPlayer = findViewById(R.id.layoutPlayer);

        cardAula1 = findViewById(R.id.cardAula1);
        cardAula2 = findViewById(R.id.cardAula2);
        rbAula1 = findViewById(R.id.rbAula1);
        rbAula2 = findViewById(R.id.rbAula2);

        tvDuracaoAula1 = findViewById(R.id.tvDuracaoAula1);
        tvDuracaoAula2 = findViewById(R.id.tvDuracaoAula2);

        tvTituloAudio = findViewById(R.id.tvTituloAudio);
        tvTempo = findViewById(R.id.tvTempo);
        seekBar = findViewById(R.id.seekBar);

        btnReproduzir = findViewById(R.id.btnReproduzir);
        btnEncerrar = findViewById(R.id.btnEncerrar);

        // Impede que o utilizador arraste a SeekBar manualmente se desejar apenas leitura,
        // ou mantenha habilitado apenas para exibição visual:
        seekBar.setEnabled(false);
    }

    private void carregarDuracoesReaisDosAudios() {
        // Lê a duração real dos arquivos em res/raw para mostrar na tela inicial
        tvDuracaoAula1.setText(obterDuracaoFormatada(RES_AULA_1));
        tvDuracaoAula2.setText(obterDuracaoFormatada(RES_AULA_2));
    }

    private String obterDuracaoFormatada(int resId) {
        MediaPlayer mp = MediaPlayer.create(this, resId);
        if (mp != null) {
            int duracao = mp.getDuration();
            mp.release();
            return formatarTempo(duracao);
        }
        return "00:00";
    }

    private void configurarCliques() {
        cardAula1.setOnClickListener(v -> selecionarAula(1));
        cardAula2.setOnClickListener(v -> selecionarAula(2));

        btnReproduzir.setOnClickListener(v -> {
            // Requisito 1: Impede iniciar outra instância se já estiver a tocar
            if (AudioService.isAulaEmAndamento()) {
                Toast.makeText(this, "Já existe uma aula em reprodução.", Toast.LENGTH_SHORT).show();
                atualizarEstadoTela();
                return;
            }

            String tituloEscolhido = (aulaSelecionada == 1) ? TITULO_AULA_1 : TITULO_AULA_2;
            int audioEscolhido = (aulaSelecionada == 1) ? RES_AULA_1 : RES_AULA_2;

            Intent serviceIntent = new Intent(this, AudioService.class);
            serviceIntent.setAction(AudioService.ACTION_START);
            serviceIntent.putExtra(AudioService.EXTRA_AUDIO_RES, audioEscolhido);
            serviceIntent.putExtra(AudioService.EXTRA_AUDIO_TITULO, tituloEscolhido);

            ContextCompat.startForegroundService(this, serviceIntent);

            // Atualiza imediatamente para a tela do player
            tvTituloAudio.setText(tituloEscolhido);
            mostrarTelaPlayer();
            iniciarLoopAtualizacao();
        });

        btnEncerrar.setOnClickListener(v -> {
            Intent stopIntent = new Intent(this, AudioService.class);
            stopIntent.setAction(AudioService.ACTION_STOP);
            startService(stopIntent);

            pararLoopAtualizacao();
            mostrarTelaSelecao();
        });
    }

    private void selecionarAula(int numero) {
        aulaSelecionada = numero;
        if (numero == 1) {
            rbAula1.setChecked(true);
            rbAula2.setChecked(false);
            cardAula1.setCardBackgroundColor(Color.parseColor("#EAF4F1"));
            cardAula1.setStrokeColor(Color.parseColor("#005B41"));
            cardAula2.setCardBackgroundColor(Color.WHITE);
            cardAula2.setStrokeColor(Color.parseColor("#CCCCCC"));
        } else {
            rbAula1.setChecked(false);
            rbAula2.setChecked(true);
            cardAula2.setCardBackgroundColor(Color.parseColor("#EAF4F1"));
            cardAula2.setStrokeColor(Color.parseColor("#005B41"));
            cardAula1.setCardBackgroundColor(Color.WHITE);
            cardAula1.setStrokeColor(Color.parseColor("#CCCCCC"));
        }
    }

    private void configurarAtualizadorDeProgresso() {
        atualizadorProgresso = new Runnable() {
            @Override
            public void run() {
                if (AudioService.isAulaEmAndamento()) {
                    int atualMs = AudioService.getPosicaoAtualMs();
                    int totalMs = AudioService.getDuracaoTotalMs();

                    tvTituloAudio.setText(AudioService.getTituloAtual());
                    seekBar.setMax(totalMs);
                    seekBar.setProgress(atualMs);

                    String textoTempo = formatarTempo(atualMs) + " de " + formatarTempo(totalMs);
                    tvTempo.setText(textoTempo);

                    // Agenda a próxima atualização em 500ms
                    handler.postDelayed(this, 500);
                } else {
                    // Se o áudio terminou sozinho (Requisito 6), volta para a seleção
                    mostrarTelaSelecao();
                }
            }
        };
    }

    private void iniciarLoopAtualizacao() {
        handler.removeCallbacks(atualizadorProgresso);
        handler.post(atualizadorProgresso);
    }

    private void pararLoopAtualizacao() {
        handler.removeCallbacks(atualizadorProgresso);
    }

    private void atualizarEstadoTela() {
        if (AudioService.isAulaEmAndamento()) {
            mostrarTelaPlayer();
            iniciarLoopAtualizacao();
        } else {
            pararLoopAtualizacao();
            mostrarTelaSelecao();
        }
    }

    private void mostrarTelaPlayer() {
        layoutSelecao.setVisibility(View.GONE);
        layoutPlayer.setVisibility(View.VISIBLE);
    }

    private void mostrarTelaSelecao() {
        layoutPlayer.setVisibility(View.GONE);
        layoutSelecao.setVisibility(View.VISIBLE);
    }

    private String formatarTempo(int milissegundos) {
        int totalSegundos = milissegundos / 1000;
        int minutos = totalSegundos / 60;
        int segundos = totalSegundos % 60;
        return String.format(Locale.getDefault(), "%02d:%02d", minutos, segundos);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Requisito 4: Ao retornar ao app, sincroniza imediatamente com o Service
        atualizarEstadoTela();
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Pausa apenas o loop visual da Activity; o Service continua rodando em segundo plano
        pararLoopAtualizacao();
    }
}