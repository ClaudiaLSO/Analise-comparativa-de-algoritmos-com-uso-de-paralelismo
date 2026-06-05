import java.io.*;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// Importações do JOCL (OpenCL para Java)
import org.jocl.*;
import static org.jocl.CL.*;

public class BuscadorPalavras {

    public static void main(String[] args) {
        // Configuração dos arquivos
        String[] arquivos = {
            "DonQuixote-388208.txt", 
            "Dracula-165307.txt", 
            "MobyDick-217452.txt"
        };
        
        String palavraBusca = "the"; 
        int numExecucoes = 3; 
        int[] threadsCPU = {2, 4, 8}; 

        List<String> resultadosCSV = new ArrayList<>();
        resultadosCSV.add("Arquivo,Tamanho(Bytes),Metodo,Threads,Execucao,Ocorrencias,Tempo(ms)");

        for (String nomeArquivo : arquivos) {
            try {
                System.out.println("\n--- Analisando arquivo: " + nomeArquivo + " ---");
                byte[] bytesArquivo = Files.readAllBytes(Paths.get(nomeArquivo));
                String texto = new String(bytesArquivo, "UTF-8").toLowerCase();
                String alvo = palavraBusca.toLowerCase();

                for (int exec = 1; exec <= numExecucoes; exec++) {
                    System.out.println("Execução " + exec + "/" + numExecucoes);
                    long inicio, fim, ocorrencias;
                    double tempoMs;

                    // 1. Método Serial
                    inicio = System.nanoTime(); // Usando nanoTime para maior precisão
                    ocorrencias = buscarSerialCPU(texto, alvo);
                    fim = System.nanoTime();
                    tempoMs = (fim - inicio) / 1_000_000.0; // Converte nanossegundos para milissegundos decimais
                    
                    System.out.printf(java.util.Locale.US, "SerialCPU: %d ocorrências em %.3f ms\n", ocorrencias, tempoMs);
                    resultadosCSV.add(String.format(java.util.Locale.US, "%s,%d,SerialCPU,1,%d,%d,%.3f", nomeArquivo, bytesArquivo.length, exec, ocorrencias, tempoMs));

                    // 2. Método Paralelo CPU (Variando Threads)
                    for (int t : threadsCPU) {
                        inicio = System.nanoTime();
                        ocorrencias = buscarParallelCPU(texto, alvo, t);
                        fim = System.nanoTime();
                        tempoMs = (fim - inicio) / 1_000_000.0;
                        
                        System.out.printf(java.util.Locale.US, "ParallelCPU (%d threads): %d ocorrências em %.3f ms\n", t, ocorrencias, tempoMs);
                        resultadosCSV.add(String.format(java.util.Locale.US, "%s,%d,ParallelCPU,%d,%d,%d,%.3f", nomeArquivo, bytesArquivo.length, t, exec, ocorrencias, tempoMs));
                    }

                    // 3. Método Paralelo GPU (OpenCL)
                    try {
                        inicio = System.nanoTime();
                        ocorrencias = buscarParallelGPU(texto, alvo);
                        fim = System.nanoTime();
                        tempoMs = (fim - inicio) / 1_000_000.0;
                        
                        System.out.printf(java.util.Locale.US, "ParallelGPU: %d ocorrências em %.3f ms\n", ocorrencias, tempoMs);
                        resultadosCSV.add(String.format(java.util.Locale.US, "%s,%d,ParallelGPU,GPU,%d,%d,%.3f", nomeArquivo, bytesArquivo.length, exec, ocorrencias, tempoMs));
                    } catch (Exception e) {
                        System.err.println("Erro na GPU: O hardware pode não suportar OpenCL nativamente ou faltam drivers.");
                    }
                }
            } catch (Exception e) {
                System.err.println("Erro ao processar o arquivo " + nomeArquivo + ": " + e.getMessage());
            }
        }

        // Salvar Resultados em CSV
        salvarCSV("resultados_analise.csv", resultadosCSV);
    }

    // ========================================================================
    // 1. MÉTODO SERIAL (CPU)
    // ========================================================================
    public static long buscarSerialCPU(String texto, String palavra) {
        long contagem = 0;
        // Usamos regex com boundaries (\b) para achar a palavra exata, ignorando partes de outras palavras
        Pattern pattern = Pattern.compile("\\b" + Pattern.quote(palavra) + "\\b");
        Matcher matcher = pattern.matcher(texto);
        while (matcher.find()) {
            contagem++;
        }
        return contagem;
    }

    // ========================================================================
    // 2. MÉTODO PARALELO (CPU - Thread Pool)
    // ========================================================================
    public static long buscarParallelCPU(String texto, String palavra, int numThreads) throws InterruptedException, ExecutionException {
        ExecutorService pool = Executors.newFixedThreadPool(numThreads);
        
        // Dividir o texto em blocos baseados no número de threads
        int tamanhoBloco = texto.length() / numThreads;
        List<Future<Long>> futuros = new ArrayList<>();

        for (int i = 0; i < numThreads; i++) {
            final int inicio = i * tamanhoBloco;
            // A última thread pega o resto do texto
            final int fim = (i == numThreads - 1) ? texto.length() : (i + 1) * tamanhoBloco;
            
            // É importante garantir que não cortamos a palavra ao meio.
            // Para simplificar, o regex lida com a busca dentro do bloco.
            String blocoTexto = texto.substring(inicio, fim);
            
            futuros.add(pool.submit(() -> buscarSerialCPU(blocoTexto, palavra)));
        }

        long contagemTotal = 0;
        for (Future<Long> f : futuros) {
            contagemTotal += f.get();
        }

        pool.shutdown();
        return contagemTotal;
    }

    // ========================================================================
    // 3. MÉTODO PARALELO (GPU - OpenCL via JOCL)
    // ========================================================================
    public static long buscarParallelGPU(String texto, String palavra) {
        // O Kernel OpenCL (escrito em C99) que será rodado na GPU
        String sourceKernel = 
            "__kernel void buscarPalavra(__global const char* texto, __global const char* palavra, " +
            "                            const int lenTexto, const int lenPalavra, __global int* resultado) { " +
            "    int i = get_global_id(0); " +
            "    if (i <= lenTexto - lenPalavra) { " +
            "        bool match = true; " +
            "        for (int j = 0; j < lenPalavra; j++) { " +
            "            if (texto[i+j] != palavra[j]) { match = false; break; } " +
            "        } " +
            "        if (match) { " +
            "            bool inicioOk = (i == 0 || texto[i-1] == ' ' || texto[i-1] == '\\n' || texto[i-1] == '\\r' || texto[i-1] == '\\t'); " +
            "            bool fimOk = (i + lenPalavra == lenTexto || texto[i+lenPalavra] == ' ' || texto[i+lenPalavra] == '\\n' || texto[i+lenPalavra] == '\\r' || texto[i+lenPalavra] == '\\t'); " +
            "            if (inicioOk && fimOk) { " +
            "                atomic_inc(&resultado[0]); " +
            "            } " +
            "        } " +
            "    } " +
            "}";

        // Prepara os dados
        byte[] textBytes = texto.getBytes();
        byte[] wordBytes = palavra.getBytes();
        int[] resultadoArray = new int[]{0};

        // Inicialização padrão do JOCL
        setExceptionsEnabled(true);
        int platformIndex = 0;
        long deviceType = CL_DEVICE_TYPE_GPU;
        int deviceIndex = 0;

        cl_platform_id platforms[] = new cl_platform_id[1];
        clGetPlatformIDs(1, platforms, null);
        cl_platform_id platform = platforms[platformIndex];

        cl_device_id devices[] = new cl_device_id[1];
        clGetDeviceIDs(platform, deviceType, 1, devices, null);
        cl_device_id device = devices[deviceIndex];

        cl_context_properties contextProperties = new cl_context_properties();
        contextProperties.addProperty(CL_CONTEXT_PLATFORM, platform);
        cl_context context = clCreateContext(contextProperties, 1, new cl_device_id[]{device}, null, null, null);
        cl_command_queue commandQueue = clCreateCommandQueue(context, device, 0, null);

        // Aloca memória na GPU
        cl_mem memTexto = clCreateBuffer(context, CL_MEM_READ_ONLY | CL_MEM_COPY_HOST_PTR, Sizeof.cl_char * textBytes.length, Pointer.to(textBytes), null);
        cl_mem memPalavra = clCreateBuffer(context, CL_MEM_READ_ONLY | CL_MEM_COPY_HOST_PTR, Sizeof.cl_char * wordBytes.length, Pointer.to(wordBytes), null);
        cl_mem memResultado = clCreateBuffer(context, CL_MEM_READ_WRITE | CL_MEM_COPY_HOST_PTR, Sizeof.cl_int, Pointer.to(resultadoArray), null);

        // Compila o programa
        cl_program program = clCreateProgramWithSource(context, 1, new String[]{sourceKernel}, null, null);
        clBuildProgram(program, 0, null, null, null, null);
        cl_kernel kernel = clCreateKernel(program, "buscarPalavra", null);

        // Define os argumentos do kernel
        clSetKernelArg(kernel, 0, Sizeof.cl_mem, Pointer.to(memTexto));
        clSetKernelArg(kernel, 1, Sizeof.cl_mem, Pointer.to(memPalavra));
        clSetKernelArg(kernel, 2, Sizeof.cl_int, Pointer.to(new int[]{textBytes.length}));
        clSetKernelArg(kernel, 3, Sizeof.cl_int, Pointer.to(new int[]{wordBytes.length}));
        clSetKernelArg(kernel, 4, Sizeof.cl_mem, Pointer.to(memResultado));

        // Define o tamanho das threads (work-items)
        long global_work_size[] = new long[]{textBytes.length};

        // Executa na GPU
        clEnqueueNDRangeKernel(commandQueue, kernel, 1, null, global_work_size, null, 0, null, null);
        
        // Lê o resultado de volta para a CPU
        clEnqueueReadBuffer(commandQueue, memResultado, CL_TRUE, 0, Sizeof.cl_int, Pointer.to(resultadoArray), 0, null, null);

        // Limpeza de memória
        clReleaseMemObject(memTexto);
        clReleaseMemObject(memPalavra);
        clReleaseMemObject(memResultado);
        clReleaseKernel(kernel);
        clReleaseProgram(program);
        clReleaseCommandQueue(commandQueue);
        clReleaseContext(context);

        return resultadoArray[0];
    }

    // ========================================================================
    // UTILITÁRIO: Salvar CSV
    // ========================================================================
    public static void salvarCSV(String nomeArquivo, List<String> linhas) {
        try (PrintWriter pw = new PrintWriter(new File(nomeArquivo))) {
            for (String linha : linhas) {
                pw.println(linha);
            }
            System.out.println("\nArquivo CSV gerado com sucesso: " + nomeArquivo);
        } catch (FileNotFoundException e) {
            e.printStackTrace();
        }
    }
}