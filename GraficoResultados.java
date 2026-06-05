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
        super("Gráfico de Desempenho - Computação Paralela");

        DefaultCategoryDataset dataset = new DefaultCategoryDataset();
        Map<String, double[]> dadosMedia = new HashMap<>();

        try (BufferedReader br = new BufferedReader(new FileReader("resultados_analise.csv"))) {
            String linha = br.readLine(); 
            
            while ((linha = br.readLine()) != null) {
                String[] colunas = linha.split(",");
                
                String arquivo = colunas[0].replace(".txt", ""); 
                String metodo = colunas[2];
                String threads = colunas[3];
                double tempo = Double.parseDouble(colunas[6]);

                String labelMetodo = metodo.equals("ParallelCPU") ? "Parallel CPU (" + threads + " threads)" : metodo;
                String chave = arquivo + "|" + labelMetodo;

                dadosMedia.putIfAbsent(chave, new double[]{0.0, 0.0});
                dadosMedia.get(chave)[0] += tempo; 
                dadosMedia.get(chave)[1] += 1.0;   
            }

            for (Map.Entry<String, double[]> entry : dadosMedia.entrySet()) {
                String[] partes = entry.getKey().split("\\|");
                String arquivo = partes[0];
                String labelMetodo = partes[1];
                
                double soma = entry.getValue()[0];
                double quantidade = entry.getValue()[1];
                double mediaTempo = soma / quantidade;
                
                dataset.addValue(mediaTempo, labelMetodo, arquivo);
            }

        } catch (Exception e) {
            System.err.println("Erro ao ler o arquivo CSV. Verifique se ele está na pasta correta!");
            e.printStackTrace();
        }

        JFreeChart grafico = ChartFactory.createBarChart(
                "Comparação de Tempo Médio (ms)", 
                "Arquivos de Texto",              
                "Tempo Médio de Execução (ms)",   
                dataset,
                PlotOrientation.VERTICAL,
                true,  
                true,  
                false  
        );

        ChartPanel painel = new ChartPanel(grafico);
        painel.setPreferredSize(new java.awt.Dimension(900, 600)); 
        
        setContentPane(painel);
    }

    public static void main(String[] args) {
        java.awt.EventQueue.invokeLater(() -> {
            GraficoResultados janela = new GraficoResultados();
            janela.pack();
            janela.setLocationRelativeTo(null); 
            janela.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE); 
            janela.setVisible(true); 
        });
    }
}
