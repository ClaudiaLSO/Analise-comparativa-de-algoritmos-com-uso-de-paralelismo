import javax.swing.JFrame;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.data.category.DefaultCategoryDataset;

import java.io.BufferedReader;
import java.io.FileReader;
import java.util.HashMap;
import java.util.Map;

public class GraficoResultados extends JFrame {

    public GraficoResultados() {
        // Título da Janela do Swing
        super("Gráfico de Desempenho - Computação Paralela");

        // Cria o conjunto de dados para o gráfico
        DefaultCategoryDataset dataset = new DefaultCategoryDataset();

        // Estrutura para calcular a média (Chave: "Arquivo|Metodo", Valor: [somaTempos, contagem])
        Map<String, double[]> dadosMedia = new HashMap<>();

        try (BufferedReader br = new BufferedReader(new FileReader("resultados_analise.csv"))) {
            String linha = br.readLine(); // Pula a primeira linha (cabeçalho)
            
            while ((linha = br.readLine()) != null) {
                String[] colunas = linha.split(",");
                
                // Extraindo as colunas com base no CSV gerado
                String arquivo = colunas[0].replace(".txt", ""); // Remove o .txt para ficar bonito
                String metodo = colunas[2];
                String threads = colunas[3];
                double tempo = Double.parseDouble(colunas[6]);

                // Ajusta o nome para exibir direitinho no gráfico
                String labelMetodo = metodo.equals("ParallelCPU") ? "Parallel CPU (" + threads + " threads)" : metodo;
                String chave = arquivo + "|" + labelMetodo;

                // Soma os tempos para calcular a média depois
                dadosMedia.putIfAbsent(chave, new double[]{0.0, 0.0});
                dadosMedia.get(chave)[0] += tempo; // Soma dos tempos
                dadosMedia.get(chave)[1] += 1.0;   // Quantidade de execuções
            }

            // Agora, calcula a média e adiciona ao gráfico
            for (Map.Entry<String, double[]> entry : dadosMedia.entrySet()) {
                String[] partes = entry.getKey().split("\\|");
                String arquivo = partes[0];
                String labelMetodo = partes[1];
                
                double soma = entry.getValue()[0];
                double quantidade = entry.getValue()[1];
                double mediaTempo = soma / quantidade;
                
                // Adiciona o dado no formato: (Valor Eixo Y, Legenda da Cor, Categoria Eixo X)
                dataset.addValue(mediaTempo, labelMetodo, arquivo);
            }

        } catch (Exception e) {
            System.err.println("Erro ao ler o arquivo CSV. Verifique se ele está na pasta correta!");
            e.printStackTrace();
        }

        // Cria o Gráfico de Barras usando a API JFreeChart
        JFreeChart grafico = ChartFactory.createBarChart(
                "Comparação de Tempo Médio (ms)", // Título do Gráfico
                "Arquivos de Texto",              // Eixo X
                "Tempo Médio de Execução (ms)",   // Eixo Y
                dataset,
                PlotOrientation.VERTICAL,
                true,  // Mostra legenda
                true,  // Mostra tooltips (dicas ao passar o mouse)
                false  // URLs não são necessárias
        );

        // Coloca o gráfico dentro de um Painel do Swing
        ChartPanel painel = new ChartPanel(grafico);
        painel.setPreferredSize(new java.awt.Dimension(900, 600)); // Tamanho da janela
        
        // Define o painel como conteúdo principal da Janela
        setContentPane(painel);
    }

    public static void main(String[] args) {
        // Cria e exibe a janela do Swing
        java.awt.EventQueue.invokeLater(() -> {
            GraficoResultados janela = new GraficoResultados();
            janela.pack();
            janela.setLocationRelativeTo(null); // Centraliza a janela na tela
            janela.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE); // Fecha o programa ao fechar a janela
            janela.setVisible(true); // Exibe
        });
    }
}