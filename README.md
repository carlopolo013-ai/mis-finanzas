# Mis finanzas · Minhas finanças

🇪🇸 [Castellano](#-castellano) · 🇧🇷 [Português](#-português)

---

## 🇪🇸 Castellano

App Android nativa para llevar tus gastos personales, **en reales (R$)**, con un widget de pantalla de inicio que comparte los datos con la app. Todo se guarda en el celular: no hay servidor, ni cuenta, ni internet.

### Qué hace

- **Botón + en el centro** de la barra inferior: abre el registro rápido desde cualquier pantalla.
- **Registro rápido con teclado propio**: eliges *Salió* o *Entró*, tecleas el monto en el teclado numérico de la app, escribes el **motivo** y marcas el medio (Efectivo, Nubank débito, Nubank crédito, PagBank) y, si fue por **Pix**, tocas la ficha *Pix*: queda «Nubank débito · Pix» sin perder de qué cuenta salió. Al pegar o escribir «pix» se marca solo. La categoría se sugiere sola por el motivo («uber» → Transporte) y se puede cambiar tocando su ícono. **Más opciones** abre el formulario completo (fecha y *Repetir cada mes*).
- **Tu dinero hoy**: saldo de efectivo, Nubank débito y PagBank por separado, más lo que debes de la tarjeta y lo que te queda si la pagas. Toca una cuenta para anotar su saldo real; desde ahí la app suma y resta lo que registres. **Mover entre cuentas** (sacar efectivo, depositar) no cuenta como gasto ni ingreso.
- **Meta diaria de ingresos** (Planificar → Metas): cuánto necesitas ganar por día de trabajo para cubrir el gasto mensual previsto, descontando lo ya ganado y el seguro por recibir, y la misma meta con un % extra para colchón de emergencia e inversión.
- **Suscripciones** (Planificar → Suscrip.): nombre, valor, día de cobro y medio (por defecto Nubank crédito). Muestra el total al mes y al año y cuántos días faltan para cada cobro; cada cobro se anota solo ese día y suma a la tarjeta.
- **Pegar un monto**: mantén pulsado el monto grande o toca el ícono del portapapeles. Entiende `R$ 1.234,56`, `1234.56`, `45,9` o `Total: R$ 89,90`. Si copias una línea con signo (`-45 uber nubank`), llena también el motivo y el medio. Revisa siempre el monto antes de guardar: con un solo separador seguido de tres dígitos (`1.500`) se toma como miles.
- **Inicio**: lo que te queda en el mes, cuánto entró y salió, qué % de lo que entró ya gastaste y la comparación con el mes anterior; tarjeta de crédito por pagar; gasto por categoría con **presupuestos** (aviso al 80 % y al pasarte); últimos movimientos y gasto por medio de pago.
- **Movimientos**: por día, con buscador y filtros (Todos / Salidas / Entradas). Tocar uno permite editarlo o borrarlo; todo se puede **deshacer**.
- **Planificar**: *Deudas* (saldo, cuota, vencimiento, cuotas que faltan, **Pagué la cuota**) y *Proyección a 12 meses* (marca el mes en que quedarías en rojo y cuándo termina el seguro; puede usar tu gasto real promedio).
- **Débito y crédito**: una compra con *Nubank crédito* cuenta como gasto ese día; pagar la factura va a *Pago de tarjeta* y **no** vuelve a contar. Ojo: la primera factura que pagues incluye compras de antes de usar la app; anótala como gasto normal.
- **Movimientos mensuales** (alquiler, suscripciones, sueldo…): se anotan solos cada mes. Se gestionan en *Ajustes*.
- **Ajustes**: tema Océano oscuro, claro o automático; **copia automática en Google Drive**; copia de seguridad manual y restaurar; medio de pago habitual; exportar CSV (guardar o copiar).
- **Widget**: lo que te queda en el mes, entró/salió, últimos movimientos y un botón **+** que abre el registro rápido sin entrar a la app. Se puede estirar para ver más movimientos.

### Copia automática en Google Drive (opcional)

En *Ajustes → Copia automática* toca **Activar copia en Drive**, elige Google Drive en el selector y la carpeta. Desde entonces la app reescribe el archivo `mis-finanzas-datos.json` unos segundos después de cada cambio. Está **apagada de fábrica** y se desactiva en el mismo lugar (el archivo de Drive no se borra solo).

Con la copia en Drive tus datos dejan de estar solo en el teléfono: quedan en tu cuenta de Google y Claude los lee para el informe semanal. El archivo no va cifrado (si lo estuviera, tampoco Claude podría leerlo).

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

En un archivo (`movimientos.json`) en el almacenamiento privado de la app. La app y el widget leen y escriben ahí mismo, por eso siempre muestran lo mismo. Si desinstalas la app, **se borran los datos**: guarda una copia de seguridad desde *Ajustes* o activa la copia automática en Drive.

---

## 🇧🇷 Português

App Android nativo para controlar seus gastos pessoais, **em reais (R$)**, com um widget de tela inicial que compartilha os dados com o app. Tudo fica salvo no celular: sem servidor, sem conta e sem internet.

### O que faz

- **Botão + no centro** da barra inferior: abre o registro rápido de qualquer tela.
- **Registro rápido com teclado próprio**: escolha *Salió* (saiu) ou *Entró* (entrou), digite o valor no teclado numérico do app, escreva o **motivo** e marque o meio (Efectivo, Nubank débito, Nubank crédito, PagBank) e, se foi por **Pix**, toque na ficha *Pix*: fica «Nubank débito · Pix» sem perder de qual conta saiu. Ao colar ou escrever «pix» marca sozinho. A categoria é sugerida pelo motivo («uber» → Transporte) e dá para trocar tocando no ícone. **Más opciones** abre o formulário completo (data e *Repetir cada mes*).
- **Seu dinheiro hoje**: saldo do efectivo (dinheiro), Nubank débito e PagBank separados, mais o que você deve do cartão e o que sobra se pagar. Toque numa conta para anotar o saldo real; daí em diante o app soma e subtrai o que você registrar. **Mover entre cuentas** (sacar dinheiro, depositar) não conta como gasto nem receita.
- **Meta diária de renda** (Planificar → Metas): quanto você precisa ganhar por dia de trabalho para cobrir o gasto mensal previsto, descontando o que já ganhou e o seguro a receber, e a mesma meta com um % extra para reserva de emergência e investimento.
- **Assinaturas** (Planificar → Suscrip.): nome, valor, dia da cobrança e meio (por padrão Nubank crédito). Mostra o total por mês e por ano e quantos dias faltam para cada cobrança; cada cobrança é lançada sozinha nesse dia e soma no cartão.
- **Colar um valor**: segure o valor grande ou toque no ícone da área de transferência. Entende `R$ 1.234,56`, `1234.56`, `45,9` ou `Total: R$ 89,90`. Se você copiar uma linha com sinal (`-45 uber nubank`), preenche também o motivo e o meio. Confira sempre o valor antes de salvar: um único separador seguido de três dígitos (`1.500`) é lido como milhar.
- **Inicio**: quanto sobra no mês, quanto entrou e saiu, que % do que entrou já foi gasto e a comparação com o mês anterior; cartão de crédito a pagar; gasto por categoria com **orçamentos** (aviso aos 80 % e ao estourar); últimos movimentos e gasto por meio de pagamento.
- **Movimientos**: por dia, com busca e filtros (Todos / Salidas / Entradas). Tocar num movimento permite editar ou apagar; tudo pode ser **desfeito**.
- **Planificar**: *Deudas* (saldo, parcela, vencimento, parcelas que faltam, **Pagué la cuota**) e *Proyección* de 12 meses (marca o mês em que você ficaria no vermelho e quando termina o seguro; pode usar seu gasto real médio).
- **Débito e crédito**: uma compra no *Nubank crédito* conta como gasto nesse dia; pagar a fatura vai para *Pago de tarjeta* e **não** conta de novo. Atenção: a primeira fatura que você pagar inclui compras de antes de usar o app; anote-a como gasto normal.
- **Movimentos mensais** (aluguel, assinaturas, salário…): são anotados sozinhos todo mês. Ficam em *Ajustes*.
- **Ajustes**: tema Océano escuro, claro ou automático; **cópia automática no Google Drive**; cópia de segurança manual e restaurar; meio de pagamento habitual; exportar CSV (salvar ou copiar).
- **Widget**: quanto sobra no mês, entrou/saiu, últimos movimentos e um botão **+** que abre o registro rápido sem entrar no app. Dá para esticá-lo e ver mais movimentos.

### Cópia automática no Google Drive (opcional)

Em *Ajustes → Copia automática* toque em **Activar copia en Drive**, escolha o Google Drive no seletor e a pasta. A partir daí o app regrava o arquivo `mis-finanzas-datos.json` alguns segundos depois de cada mudança. Vem **desligada** e se desativa no mesmo lugar (o arquivo no Drive não é apagado sozinho).

Com a cópia no Drive seus dados deixam de ficar só no celular: ficam na sua conta Google e o Claude os lê para o relatório semanal. O arquivo não é criptografado (se fosse, o Claude também não conseguiria lê-lo).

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

Num arquivo (`movimientos.json`) no armazenamento privado do app. O app e o widget leem e gravam ali mesmo, por isso sempre mostram o mesmo. Se você desinstalar o app, **os dados são apagados**: faça uma cópia de segurança em *Ajustes* ou ative a cópia automática no Drive.

---

Tipografías / Tipografias: [Inter](https://github.com/rsms/inter) y [Space Grotesk](https://github.com/floriankarsten/space-grotesk), licencia SIL Open Font License 1.1 (ver `licencias/OFL-fuentes.txt`).
