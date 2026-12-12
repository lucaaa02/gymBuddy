package com.example.gymtracker.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gymtracker.data.FirebaseManager
import com.example.gymtracker.models.EsercizioCatalogo
import com.example.gymtracker.models.EsercizioInScheda
import com.example.gymtracker.models.SchedaAllenamento
import com.example.gymtracker.models.repsPerSerieEffettive

private data class BozzaSchedaInMemoria(
    val id: String,
    val titolo: String,
    val esercizi: List<EsercizioInScheda>,
    val attiva: Boolean,
    val fase: Int
)

private object BozzeSchedeInMemoria {
    private val bozze = mutableMapOf<String, BozzaSchedaInMemoria>()
    fun leggi(utente: String) = bozze[utente]
    fun salva(utente: String, bozza: BozzaSchedaInMemoria) { bozze[utente] = bozza }
    fun elimina(utente: String) { bozze.remove(utente) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TabGestisciCreaScheda(
    nomeUtente: String,
    schedaDaModificare: SchedaAllenamento?,
    onModificaCompletata: () -> Unit
) {
    var mieSchede by remember { mutableStateOf(listOf<SchedaAllenamento>()) }
    var poolEsercizi by remember { mutableStateOf(listOf<EsercizioCatalogo>()) }
    var tuttiGliAllenamenti by remember { mutableStateOf(listOf<SchedaAllenamento>()) }
    var amici by remember { mutableStateOf(emptyList<String>()) }
    var amiciCaricati by remember { mutableStateOf(false) }
    var modalitaSchede by remember { mutableStateOf("home") }
    var faseEditor by remember { mutableIntStateOf(1) }
    var filtroGruppo by remember { mutableStateOf("Tutti") }
    var ricercaEsercizio by remember { mutableStateOf("") }

    var idSchedaAttuale by remember { mutableStateOf("") }
    var titoloScheda by remember { mutableStateOf("") }
    val listaEserciziInScheda = remember { mutableStateListOf<EsercizioInScheda>() }


    LaunchedEffect(nomeUtente) {
        FirebaseManager.ascoltaMieSchede(nomeUtente) { mieSchede = it }
        FirebaseManager.ascoltaCatalogoEsercizi { poolEsercizi = it }
        FirebaseManager.ascoltaAmici(nomeUtente) { amici = it; amiciCaricati = true }
        FirebaseManager.caricaTutteLeSchede { tuttiGliAllenamenti = it }
    }

    LaunchedEffect(schedaDaModificare) {
        if (schedaDaModificare != null) {
            idSchedaAttuale = schedaDaModificare.idScheda
            titoloScheda = schedaDaModificare.titoloScheda
            listaEserciziInScheda.clear()
            listaEserciziInScheda.addAll(schedaDaModificare.esercizi)
            modalitaSchede = "editor_modify"
            faseEditor = 3
        }
    }

    LaunchedEffect(nomeUtente) {
        if (schedaDaModificare == null) {
            val bozza = BozzeSchedeInMemoria.leggi(nomeUtente)
            if (bozza?.attiva == true) {
                idSchedaAttuale = bozza.id
                titoloScheda = bozza.titolo
                listaEserciziInScheda.clear()
                listaEserciziInScheda.addAll(bozza.esercizi)
                modalitaSchede = if (bozza.id.isBlank()) "editor_create" else "editor_modify"
                faseEditor = bozza.fase
            }
        }
    }

    LaunchedEffect(idSchedaAttuale, titoloScheda, listaEserciziInScheda.toList(), faseEditor) {
        if (modalitaSchede.startsWith("editor_")) {
            BozzeSchedeInMemoria.salva(
                nomeUtente,
                BozzaSchedaInMemoria(idSchedaAttuale, titoloScheda, listaEserciziInScheda.toList(), true, faseEditor)
            )
        }
    }

    val gruppiMuscolari = remember(poolEsercizi) {
        listOf("Tutti") + poolEsercizi.flatMap { it.gruppoMuscolare.split(",") }
            .map { it.trim() }.filter { it.isNotBlank() }.distinct().sorted()
    }
    val risultatiEsercizi = remember(poolEsercizi, ricercaEsercizio, filtroGruppo) {
        poolEsercizi
            .filter { ex -> ex.nome.contains(ricercaEsercizio.trim(), ignoreCase = true) }
            .filter { ex -> filtroGruppo == "Tutti" || ex.gruppoMuscolare.split(",").any { it.trim().equals(filtroGruppo, true) } }
            .sortedBy { it.nome.lowercase() }
            .take(20)
    }

    if (modalitaSchede == "home") {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("Le tue schede", fontWeight = FontWeight.Bold, fontSize = 22.sp)
                Text("Scegli cosa vuoi fare.", color = Color.Gray, fontSize = 13.sp)
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = {
                        modalitaSchede = "create_choice"
                    }, modifier = Modifier.weight(1f)) { Text("➕ CREA") }
                    OutlinedButton(onClick = { modalitaSchede = "modify_list" }, modifier = Modifier.weight(1f)) { Text("✏️ MODIFICA") }
                }
            }
        }
    } else if (modalitaSchede == "create_choice") {
        LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { TextButton(onClick = { modalitaSchede = "home" }) { Text("← Indietro") } }
            item { Text("Crea una scheda", fontWeight = FontWeight.Bold, fontSize = 22.sp) }
            item {
                Button(onClick = {
                    idSchedaAttuale = ""; titoloScheda = ""; listaEserciziInScheda.clear()
                    faseEditor = 1; modalitaSchede = "editor_create"
                }, modifier = Modifier.fillMaxWidth()) { Text("Crea da zero") }
            }
            item { Text("Oppure copia una scheda di un amico", fontWeight = FontWeight.Bold) }
            if (!amiciCaricati) item { Text("Caricamento amici…", color = Color.Gray) }
            val chiaviAmici = amici.map { it.trim().lowercase() }.toSet()
            val schedeAmici = tuttiGliAllenamenti.filter { it.nomeUtente.trim().lowercase() in chiaviAmici }
            if (amiciCaricati && schedeAmici.isEmpty()) item { Text("I tuoi amici non hanno schede disponibili.", color = Color.Gray) }
            items(schedeAmici, key = { "friend_${it.idScheda}" }) { scheda ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(scheda.titoloScheda, fontWeight = FontWeight.Bold)
                            Text("${scheda.nomeUtente} · ${scheda.esercizi.size} esercizi", color = Color.Gray, fontSize = 12.sp)
                        }
                        TextButton(onClick = {
                            idSchedaAttuale = ""; titoloScheda = "${scheda.titoloScheda} (copia)"
                            listaEserciziInScheda.clear(); listaEserciziInScheda.addAll(scheda.esercizi)
                            faseEditor = 3; modalitaSchede = "editor_create"
                        }) { Text("Copia") }
                    }
                }
            }
        }
    } else if (modalitaSchede == "modify_list") {
        LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { TextButton(onClick = { modalitaSchede = "home" }) { Text("← Indietro") } }
            item { Text("Modifica una scheda", fontWeight = FontWeight.Bold, fontSize = 22.sp) }
            if (mieSchede.isEmpty()) item { Text("Non hai ancora schede salvate.", color = Color.Gray) }
            items(mieSchede, key = { "edit_${it.idScheda}" }) { scheda ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { Text(scheda.titoloScheda, fontWeight = FontWeight.Bold); Text("${scheda.esercizi.size} esercizi", color = Color.Gray, fontSize = 12.sp) }
                        TextButton(onClick = {
                            idSchedaAttuale = scheda.idScheda; titoloScheda = scheda.titoloScheda
                            listaEserciziInScheda.clear(); listaEserciziInScheda.addAll(scheda.esercizi)
                            faseEditor = 3; modalitaSchede = "editor_modify"
                        }) { Text("Modifica") }
                        TextButton(onClick = { FirebaseManager.eliminaScheda(scheda.idScheda) }) { Text("Elimina", color = Color.Red) }
                    }
                }
            }
        }
    } else LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "editor") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    TextButton(onClick = { modalitaSchede = if (idSchedaAttuale.isBlank()) "create_choice" else "modify_list" }) { Text("← Indietro") }
                    Text(if (idSchedaAttuale.isBlank()) "${faseEditor}/3 · Crea scheda" else "Modifica scheda", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = MaterialTheme.colorScheme.secondary)
                    if (faseEditor == 1) {
                        OutlinedTextField(value = titoloScheda, onValueChange = { titoloScheda = it }, label = { Text("1 · Nome della scheda") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Button(onClick = { if (titoloScheda.isNotBlank()) faseEditor = 2 }, enabled = titoloScheda.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("CONTINUA AGLI ESERCIZI") }
                    }
                    if (faseEditor >= 2) {
                        Text("2 · Aggiungi tutti gli esercizi", fontWeight = FontWeight.Bold, color = Color.Gray)
                        OutlinedTextField(
                            value = ricercaEsercizio,
                            onValueChange = { ricercaEsercizio = it },
                            label = { Text("Cerca esercizio per nome") },
                            placeholder = { Text("Scrivi almeno 2 lettere") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            gruppiMuscolari.forEach { gruppo -> FilterChip(selected = filtroGruppo == gruppo, onClick = { filtroGruppo = gruppo }, label = { Text(gruppo) }) }
                        }
                    }
                    if (faseEditor >= 3) Text("3 · Imposta serie, ripetizioni e note sotto ogni esercizio", fontWeight = FontWeight.Bold, color = Color.Gray)
                }
            }
        }

        if (faseEditor >= 2) {
            item(key = "search_results") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    when {
                        ricercaEsercizio.trim().length < 2 && filtroGruppo == "Tutti" ->
                            Text("Digita almeno 2 lettere o scegli un gruppo muscolare per vedere gli esercizi.", color = Color.Gray, fontSize = 12.sp)
                        risultatiEsercizi.isEmpty() -> Text("Nessun esercizio trovato.", color = Color.Gray, fontSize = 12.sp)
                        else -> {
                            Text("Risultati (${risultatiEsercizi.size}${if (risultatiEsercizi.size == 20) "+" else ""})", fontWeight = FontWeight.SemiBold)
                            risultatiEsercizi.forEach { ex ->
                                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text(ex.nome, fontWeight = FontWeight.SemiBold)
                                            Text(ex.gruppoMuscolare, color = Color.Gray, fontSize = 11.sp)
                                        }
                                        TextButton(onClick = {
                                            listaEserciziInScheda.add(EsercizioInScheda(idEsercizio = ex.id, nomeEsercizio = ex.nome))
                                        }) { Text("Aggiungi") }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item { Text("Aggiunti: ${listaEserciziInScheda.size}", fontWeight = FontWeight.SemiBold) }
            if (faseEditor == 2) item { Button(onClick = { if (listaEserciziInScheda.isNotEmpty()) faseEditor = 3 }, enabled = listaEserciziInScheda.isNotEmpty(), modifier = Modifier.fillMaxWidth()) { Text("CONTINUA") } }
        }
        if (faseEditor >= 2) {
            itemsIndexed(listaEserciziInScheda, key = { index, ex -> "exercise-$index-${ex.idEsercizio}" }) { index, ex ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(ex.nomeEsercizio, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            IconButton(onClick = { listaEserciziInScheda.removeAt(index) }) { Text("🗑️") }
                        }
                        Text("${ex.serieTarget} serie · ${ex.repsPerSerieEffettive().joinToString(" / ")} ripetizioni", color = MaterialTheme.colorScheme.secondary, fontSize = 12.sp)
                        ex.repsPerSerieEffettive().forEachIndexed { serieIndex, reps ->
                            OutlinedTextField(
                                value = reps.toString(),
                                onValueChange = { testo ->
                                    val valori = ex.repsPerSerieEffettive().toMutableList()
                                    valori[serieIndex] = testo.toIntOrNull() ?: 0
                                    listaEserciziInScheda[index] = ex.copy(repsTarget = valori.firstOrNull { it > 0 } ?: ex.repsTarget, repsPerSerie = valori)
                                },
                                label = { Text("Serie ${serieIndex + 1} · ripetizioni") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                enabled = ex.serieTarget > 1,
                                onClick = {
                                    val valori = ex.repsPerSerieEffettive().dropLast(1)
                                    listaEserciziInScheda[index] = ex.copy(serieTarget = valori.size, repsPerSerie = valori)
                                }, modifier = Modifier.weight(1f)
                            ) { Text("− Rimuovi serie") }
                            Button(
                                enabled = ex.serieTarget < 30,
                                onClick = {
                                    val valori = ex.repsPerSerieEffettive() + (ex.repsPerSerieEffettive().lastOrNull() ?: ex.repsTarget)
                                    listaEserciziInScheda[index] = ex.copy(serieTarget = valori.size, repsPerSerie = valori)
                                }, modifier = Modifier.weight(1f)
                            ) { Text("+ Aggiungi serie") }
                        }
                        OutlinedTextField(value = ex.note, onValueChange = { listaEserciziInScheda[index] = ex.copy(note = it) }, label = { Text("Note (facoltative)") }, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
            item {
                Button(onClick = {
                    if (titoloScheda.isNotBlank() && listaEserciziInScheda.isNotEmpty()) {
                        FirebaseManager.salvaOAggiornaScheda(SchedaAllenamento(idSchedaAttuale, nomeUtente, titoloScheda.trim(), listaEserciziInScheda.toList()))
                        BozzeSchedeInMemoria.elimina(nomeUtente); idSchedaAttuale = ""; titoloScheda = ""; listaEserciziInScheda.clear()
                        modalitaSchede = "home"; onModificaCompletata()
                    }
                }, enabled = titoloScheda.isNotBlank() && listaEserciziInScheda.isNotEmpty(), modifier = Modifier.fillMaxWidth()) { Text("SALVA SCHEDA") }
            }
        }
    }

}
