# Mis finanzas · Minhas finanças

🇪🇸 [Castellano](#-castellano) · 🇧🇷 [Português](#-português)

---

## 🇪🇸 Castellano

App Android nativa para llevar tus gastos personales, **en reales (R$)**, con un widget de pantalla de inicio que comparte los datos con la app. Todo se guarda en el celular: no hay servidor, ni cuenta, ni internet.

### Qué hace

- **Registrar movimientos** con monto, nombre y categoría.
- **Salidas con `-`, entradas con `+`** delante de la cifra:

  | Escribes | Resultado |
  |---|---|
  | `-45 supermercado` | salida de R$ 45, categoría *Supermercado* |
  | `+100 sueldo` | entrada de R$ 100, categoría *Trabajo* |
  | `-1.234,50 alquiler` | salida de R$ 1.234,50, categoría *Alquiler* |
  | `18/12 -30 uber` | salida de R$ 30 con fecha 18/12 (sin fecha = hoy) |

  El signo es obligatorio. La categoría se deduce del nombre; con **Formulario completo** la eliges a mano. Tocar un movimiento de la lista permite editarlo o borrarlo, y cada alta o baja se puede **deshacer**.
- **Resumen del mes**: saldo, cuánto **entró** y cuánto **salió**, con navegación entre meses, y la lista de movimientos por día.
- **Medios de pago** (Efectivo, Nubank débito, Nubank crédito, PagBank): agrega la palabra a la línea (`-45 supermercado nubank`) o elígelo en el formulario. La app recuerda el último que usaste.
- **Registro rápido**: eliges *Salió (−)* o *Entró (+)*, escribes el monto y el **motivo**, marcas con qué pagaste o dónde entra la plata (Efectivo, Nubank débito, Nubank crédito, PagBank) y la categoría se sugiere sola a partir del motivo (se puede cambiar).
- **Tema Océano** oscuro, claro o automático (según el teléfono), en *Datos → Apariencia*. El widget también cambia.
- **Débito y crédito**: `-80 supermercado credito` es una compra con *Nubank crédito* y cuenta como gasto ese día. Pagar la factura (`-1.200 fatura`) va a *Pago de tarjeta* y **no** vuelve a contar en «Salió». *Resumen* muestra **Tarjeta de crédito por pagar**. Ojo: la primera factura que pagues incluye compras de antes de usar la app; anótala como gasto normal (`-1.200 compras tarjeta`).
- **Movimientos mensuales**: en el formulario completo marca **Repetir cada mes** (alquiler, suscripciones, sueldo…) y la app lo anota sola cada mes ese día (🔁). Se gestionan al final de *Movimientos*.
- **Copia de seguridad**: en *Datos*, **Guardar copia** crea un archivo con todo (guárdalo en Google Drive o en tu correo) y **Restaurar copia** lo vuelve a cargar, por ejemplo en un celular nuevo. La app avisa si pasan más de 30 días sin copia.
- **Presupuestos por categoría**: en *Resumen* ves el gasto de cada categoría con una barra contra su presupuesto (aviso al 80 % y al pasarte) y el gasto por medio de pago.
- **Deudas**: acreedor, saldo, cuota y día de vencimiento; deuda total, cuotas por mes y días que faltan. **Pagué la cuota** descuenta el saldo y anota el gasto.
- **Proyección a 12 meses**: ingresos, seguro de desempleo (hasta qué mes), gasto estimado y ahorro inicial → cuánto te falta o sobra cada mes y acumulado. Puede usar tu gasto real promedio.
- **Exportar CSV** para Excel / Google Sheets (punto y coma, coma decimal): guardar en un archivo o copiar.
- **Widget**: saldo del mes, entró/salió y los últimos movimientos (nombre y categoría), con el botón **+ Registrar** para anotar uno al instante sin abrir la app. Se puede estirar para ver más movimientos.

### Descargar e instalar el APK (sin Android Studio)

El APK lo compila GitHub Actions automáticamente en cada cambio.

1. **En el celular**, abre la página de [**Releases**](../../releases/latest) de este repositorio y baja **`MisFinanzas.apk`** de la *Última versión*. Enlace directo: [`MisFinanzas.apk`](../../releases/latest/download/MisFinanzas.apk).
   - Si el repositorio es privado, primero tienes que iniciar sesión en GitHub en el navegador del celular.
   - Alternativa: pestaña **Actions** → la última ejecución verde → *Artifacts* → `MisFinanzas-apk` (baja un `.zip`; descomprímelo para sacar el APK).
2. Abre el archivo descargado. Android te pedirá permitir **«Instalar apps desconocidas»** para tu navegador (o gestor de archivos): acéptalo solo para esta instalación.
3. Si Google Play Protect avisa de una app no verificada, toca **Instalar de todos modos**. Es normal: la app no está en la Play Store.
4. **Poner el widget**: mantén pulsado un espacio vacío de la pantalla de inicio → **Widgets** → **Mis finanzas** → arrástralo a la pantalla.

**Actualizar**: descarga e instala el APK nuevo encima; **no se pierden los datos** (todas las versiones se firman con la misma clave, incluida en `keystore/`).

> ℹ️ Esa clave de firma es pública y sirve solo para poder actualizar sin desinstalar. No la uses para publicar en la Play Store.

### Compilar tú mismo (opcional)

Con JDK 17 y el SDK de Android: `./gradlew assembleRelease`. El APK queda en `app/build/outputs/apk/release/`. Tests de la lógica: `./gradlew testDebugUnitTest`.

### Dónde se guardan los datos

En un archivo (`movimientos.json`) en el almacenamiento privado de la app. La app y el widget leen y escriben ahí mismo, por eso siempre muestran lo mismo. Si desinstalas la app, **se borran los datos**: guarda una copia de seguridad desde *Datos*.

---

## 🇧🇷 Português

App Android nativo para controlar seus gastos pessoais, **em reais (R$)**, com um widget de tela inicial que compartilha os dados com o app. Tudo fica salvo no celular: sem servidor, sem conta e sem internet.

### O que faz

- **Registrar movimentos** com valor, nome e categoria.
- **Saídas com `-`, entradas com `+`** na frente do valor:

  | Você digita | Resultado |
  |---|---|
  | `-45 supermercado` | saída de R$ 45, categoria *Supermercado* |
  | `+100 salário` | entrada de R$ 100, categoria *Trabalho* |
  | `-1.234,50 aluguel` | saída de R$ 1.234,50, categoria *Aluguel* |
  | `18/12 -30 uber` | saída de R$ 30 com data 18/12 (sem data = hoje) |

  O sinal é obrigatório. A categoria é deduzida do nome; no **Formulário completo** você escolhe à mão. Tocar num movimento da lista permite editá-lo ou apagá-lo, e cada inclusão ou exclusão pode ser **desfeita**.
- **Resumo do mês**: saldo, quanto **entrou** e quanto **saiu**, com navegação entre meses, e a lista de movimentos por dia.
- **Meios de pagamento** (Efectivo, Nubank débito, Nubank crédito, PagBank): acrescente a palavra na linha (`-45 supermercado nubank`, `dinheiro` também vale) ou escolha no formulário. O app lembra o último usado.
- **Registro rápido**: escolha *Salió (−)* ou *Entró (+)*, digite o valor e o **motivo**, marque com o que pagou ou onde entra o dinheiro (Efectivo, Nubank débito, Nubank crédito, PagBank); a categoria é sugerida a partir do motivo (dá para trocar).
- **Tema Océano** escuro, claro ou automático (conforme o celular), em *Datos → Apariencia*. O widget também muda.
- **Débito e crédito**: `-80 supermercado credito` é uma compra no *Nubank crédito* e conta como gasto nesse dia. Pagar a fatura (`-1.200 fatura`) vai para *Pago de tarjeta* e **não** conta de novo em «Salió». O *Resumen* mostra **Tarjeta de crédito por pagar** (cartão a pagar). Atenção: a primeira fatura que você pagar inclui compras de antes de usar o app; anote-a como gasto normal (`-1.200 compras cartão`).
- **Movimentos mensais**: no formulário completo marque **Repetir cada mes** (aluguel, assinaturas, salário…) e o app anota sozinho todo mês nesse dia (🔁). Ficam no final de *Movimientos*.
- **Cópia de segurança**: em *Datos*, **Guardar copia** cria um arquivo com tudo (salve no Google Drive ou no seu e-mail) e **Restaurar copia** carrega de volta, por exemplo num celular novo. O app avisa se passar mais de 30 dias sem cópia.
- **Orçamentos por categoria**: no *Resumen* você vê o gasto de cada categoria com uma barra contra o orçamento (aviso aos 80 % e ao estourar) e o gasto por meio de pagamento.
- **Dívidas**: credor, saldo, parcela e dia de vencimento; dívida total, parcelas por mês e dias que faltam. **Pagué la cuota** desconta o saldo e anota o gasto.
- **Projeção de 12 meses**: renda, seguro-desemprego (até que mês), gasto estimado e reserva inicial → quanto falta ou sobra por mês e acumulado. Pode usar seu gasto real médio.
- **Exportar CSV** para Excel / Google Planilhas (ponto e vírgula, vírgula decimal): salvar em arquivo ou copiar.
- **Widget**: saldo do mês, entrou/saiu e os últimos movimentos (nome e categoria), com o botão **+ Registrar** para anotar um na hora sem abrir o app. Dá para esticá-lo e ver mais movimentos.

> Os textos do app estão em espanhol; as palavras que você digita (`supermercado`, `mercado`, `aluguel`, `salário`, `uber`…) são reconhecidas tanto em português quanto em espanhol.

### Baixar e instalar o APK (sem Android Studio)

O APK é compilado automaticamente pelo GitHub Actions a cada alteração.

1. **No celular**, abra a página de [**Releases**](../../releases/latest) deste repositório e baixe o **`MisFinanzas.apk`** da *Última versão*. Link direto: [`MisFinanzas.apk`](../../releases/latest/download/MisFinanzas.apk).
   - Se o repositório for privado, primeiro entre na sua conta do GitHub no navegador do celular.
   - Alternativa: aba **Actions** → a última execução verde → *Artifacts* → `MisFinanzas-apk` (baixa um `.zip`; descompacte para pegar o APK).
2. Abra o arquivo baixado. O Android vai pedir para permitir **«Instalar apps desconhecidos»** para o seu navegador (ou gerenciador de arquivos): aceite só para esta instalação.
3. Se o Google Play Protect avisar sobre um app não verificado, toque em **Instalar mesmo assim**. É normal: o app não está na Play Store.
4. **Colocar o widget**: segure o dedo num espaço vazio da tela inicial → **Widgets** → **Mis finanzas** → arraste para a tela.

**Atualizar**: baixe e instale o APK novo por cima; **os dados não se perdem** (todas as versões são assinadas com a mesma chave, incluída em `keystore/`).

> ℹ️ Essa chave de assinatura é pública e serve só para poder atualizar sem desinstalar. Não a use para publicar na Play Store.

### Compilar você mesmo (opcional)

Com JDK 17 e o SDK do Android: `./gradlew assembleRelease`. O APK fica em `app/build/outputs/apk/release/`. Testes da lógica: `./gradlew testDebugUnitTest`.

### Onde os dados ficam salvos

Num arquivo (`movimientos.json`) no armazenamento privado do app. O app e o widget leem e gravam ali mesmo, por isso sempre mostram o mesmo. Se você desinstalar o app, **os dados são apagados**: faça uma cópia de segurança em *Datos*.
