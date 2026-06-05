# Análise Comparativa de Algoritmos com Uso de Paralelismo

**Curso:** Ciência da Computação  
**Instituição:** Universidade de Fortaleza (UNIFOR)  
**Disciplina:** Computação Paralela  
**Dupla:** Claudia Oliveira e Gabriel Costa  

---

## 1. Resumo
Este trabalho propõe uma análise detalhada do desempenho de diferentes algoritmos de busca em ambientes seriais e paralelos, utilizando a linguagem de programação Java. A busca por eficiência computacional é essencial em diversas aplicações, e entender como diferentes algoritmos se comportam em diferentes cenários de processamento é de suma importância. Neste estudo, serão abordados três algoritmos: serial, paralelo em CPU e paralelo em GPU. Serão realizadas análises comparativas utilizando textos como conjuntos de dados de entrada para a contagem de busca de uma palavra. Os resultados serão registrados em arquivos CSV, permitindo uma análise visual através de gráficos ou processamento adicional utilizando Java.

## 2. Introdução
A busca por eficiência computacional tornou-se um dos pilares fundamentais da tecnologia da informação e da ciência da computação, impulsionada pela necessidade constante de processar volumes massivos de dados em tempos semanticamente viáveis. Em diversas aplicações práticas, como na mineração de texto, indexação de motores de busca e processamento de linguagem natural, a contagem e a localização de termos em grandes corpos de texto representam operações críticas. Compreender como diferentes algoritmos e arquiteturas de hardware se comportam diante desses cenários é de suma importância para o desenvolvimento de sistemas otimizados.

Para investigar esses comportamentos, a abordagem adotada neste trabalho consiste no desenvolvimento de um ecossistema de testes em linguagem Java, projetado para analisar e contrastar o desempenho de três métodos de busca distintos:
* **Método SerialCPU (Versão serial na CPU):** Utilizar um loop simples para iterar sobre cada palavra do texto e contar as ocorrências, operando em um único núcleo de processamento.
* **Método ParallelCPU (Versão paralela na CPU):** Utilizar um pool de threads para dividir o texto em partes e contar as palavras em paralelo, explorando a concorrência a nível de hardware multi-core.
* **Método ParallelGPU (Versão paralela na GPU):** Utilizar OpenCL para processar o texto em paralelo na GPU, contando as palavras de forma eficiente e empregando o paradigma de paralelismo massivo.

A estratégia adotada envolve submeter esses três métodos a conjuntos de dados reais de tamanhos e naturezas variados (compostos por obras literárias clássicas), permitindo mapear com precisão o impacto do volume de dados e do meio de processamento no tempo de resposta computacional.

## 3. Metodologia
O objetivo desta etapa consistiu na **“Análise estatística dos resultados obtidos para identificar padrões de desempenho e comparar os algoritmos sob diferentes condições“**. Para que isso fosse possível, o trabalho foi estruturado e conduzido nas seguintes fases:

* **Implementação de Algoritmos:** Criação de algoritmos de busca sequenciais e paralelos em Java. A abordagem serial (*SerialCPU*) foi estruturada para avaliar o texto utilizando um único núcleo. A versão paralela em CPU (*ParallelCPU*) utilizou a API de concorrência (`ExecutorService`) para particionar o texto em blocos alocados para diferentes *threads*. A versão em placa de vídeo (*ParallelGPU*) foi desenvolvida por meio de um *kernel* nativo em C99, gerenciado dinamicamente via chamadas à API OpenCL através da biblioteca JOCL.
* **Framework de Teste:** Desenvolvimento de um framework de teste para executar e registrar os tempos de execução. Essa infraestrutura automatizada em Java foi encarregada de gerenciar o carregamento dos arquivos, realizar as validações de palavras exatas via expressões regulares (Regex) e acionar os cronômetros de alta precisão (`System.nanoTime()`) antes e depois de cada método.
* **Execução em Ambientes Variados:** Teste em diferentes ambientes para observar a variação no desempenho. O framework foi submetido a conjuntos de dados de tamanhos variados, compostos por obras literárias (*Dracula*, *Moby Dick* e *Don Quixote*). Variou-se a concorrência na CPU ajustando as *threads* ativas (2, 4 e 8). Além disso, exigiu-se a execução de 3 amostras por configuração para anular flutuações e oscilações do Sistema Operacional.
* **Registro de Dados:** Armazenamento dos tempos de execução em arquivos CSV. Todos os resultados (arquivo, método, *threads*, repetição, ocorrências e tempo em milissegundos decimais) foram exportados de forma padronizada para o arquivo `resultados_analise.csv`.
* **Análise Estatística:** Análise dos dados coletados para identificar padrões de desempenho. A partir dos dados tabulados, utilizou-se a API Java Swing nativa em conjunto com a biblioteca JFreeChart para consumir o arquivo CSV de forma automatizada, calculando a média aritmética do tempo das 3 amostras e plotando os resultados em gráficos comparativos.

## 4. Resultados e Discussão
A execução do ambiente de testes proporcionou uma compreensão profunda do desempenho relativo dos algoritmos de busca estruturados em ambientes seriais e paralelos (CPU e GPU). A tabulação dos dados em arquivos CSV permitiu uma análise visual clara, facilitando a identificação de padrões de comportamento sob diferentes volumes de massa de dados e meios de processamento.

![Gráfico de Desempenho Geral](grafico_desempenho.png)  
*Figura 1: Gráfico comparativo geral evidenciando o gargalo de barramento da GPU.*

Conforme evidenciado pelos dados coletados (Figura 1), a natureza do meio de processamento dita a eficiência do algoritmo de acordo com a carga de trabalho. A GPU (*ParallelGPU*) apresentou os maiores tempos gerais de execução (com médias superiores a 500 ms em todos os testes). Este fenômeno isola um *insight* crucial sobre o impacto do volume de dados no hardware: o alto custo de transferência de memória (Overhead de barramento *Host-to-Device*). O tempo gasto transferindo os *bytes* do arquivo da Memória RAM para a VRAM ofuscou o poder de processamento paralelo da placa. Isso prova que a arquitetura de GPU só justifica sua alta latência inicial quando aplicada a conjuntos de dados substancialmente maiores (na ordem de Gigabytes). Notou-se também que a primeira execução da GPU atingiu 3314 ms no arquivo "Don Quixote", evidenciando o alto custo de compilação em tempo de execução (JIT - *Just-In-Time*) do Kernel OpenCL.

Para isolar e analisar o ganho real das arquiteturas tradicionais, gerou-se um segundo recorte analítico focado apenas no processamento em processador central.

![Gráfico de Escalabilidade na CPU](grafico_cpu.png)  
*Figura 2: Gráfico de escalabilidade na CPU demonstrando o ganho por threads.*

Na versão executada em CPU (Figura 2), observou-se uma excelente escalabilidade. Tomando como base a execução no arquivo literário "Dracula" (890 KB), o algoritmo de processamento SerialCPU levou, em média, 24 ms. Ao ativar a técnica *ParallelCPU* utilizando 8 *threads*, o tempo reduziu significativamente para cerca de 7 ms. Fica visualmente claro que, para este volume de massa textual, a CPU é o meio mais adequado, aproveitando de forma eficiente a arquitetura multicore para acelerar a busca e reduzindo o tempo de forma inversamente proporcional à adição de *threads*.

Por fim, no aspecto lógico, observou-se uma leve variação na contagem de ocorrências na abordagem paralela (por exemplo, reduzindo de 14715 no modelo Serial para 14712 no modelo Paralelo em Moby Dick). Trata-se de um problema de fronteira (*boundary issue*), onde a segmentação exata do texto divide a palavra procurada entre duas *threads* distintas, impossibilitando sua identificação isolada e exigindo técnicas de sobreposição (*overlapping*) em cenários de produção.

## 5. Conclusão
Conclui-se que o presente estudo atingiu com êxito os objetivos propostos, demonstrando que a aplicação do paralelismo não constitui uma solução irrestrita, devendo ser estritamente alinhada à volumetria dos dados e à arquitetura de *hardware* subjacente. Para arquivos textuais na ordem de Megabytes, o processamento paralelo em arquitetura de CPU com múltiplas *threads* demonstrou ser a abordagem mais performática e viável. A GPU, apesar de seu poder massivo, sofreu com o gargalo do barramento de memória, sendo inadequada para este volume específico. O trabalho fornece informações valiosas para desenvolvedores interessados em otimizar o desempenho de algoritmos de busca em arquiteturas *multicore* e em GPU.

## 6. Referências
* ORACLE. **Java Tutorials: Concurrency**. Disponível em: <https://docs.oracle.com/javase/tutorial/essential/concurrency/>. Acesso em: 04 jun. 2026.
* JOCL. **Java bindings for OpenCL**. Disponível em: <http://www.jocl.org/>. Acesso em: 04 jun. 2026.
* PROJECT GUTENBERG. **Free eBooks Library**. Disponível em: <https://www.gutenberg.org/>. Acesso em: 04 jun. 2026.
* JFREECHART. **JFreeChart: Free Java Chart Library**. Disponível em: <https://www.jfree.org/jfreechart/>. Acesso em: 04 jun. 2026.

---

## 7. Anexos – Códigos das Implementações
Os códigos-fonte completos desenvolvidos e utilizados para este experimento estão listados abaixo e também disponíveis no repositório do GitHub.

### Link do Projeto no GitHub
**Repositório Oficial:** [https://github.com/ClaudiaLSO/Analise-comparativa-de-algoritmos-com-uso-de-paralelismo.git]
