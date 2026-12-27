package com.freaky.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal data class LibraryExercise(
    val name: String,
    val muscle: String,
    val equipment: String,
    val type: String,
    val instructions: String
)

private val exerciseLibrary = listOf(
    LibraryExercise("Supino reto com barra", "Peito", "Barra", "Composto", "Empurre a barra mantendo os pés apoiados e o controle da descida."),
    LibraryExercise("Supino reto com halteres", "Peito", "Halteres", "Composto", "Desça os halteres com controle e empurre sem bater um no outro."),
    LibraryExercise("Supino inclinado com barra", "Peito", "Barra e banco", "Composto", "Mantenha o banco inclinado e controle a amplitude."),
    LibraryExercise("Supino inclinado com halteres", "Peito", "Halteres e banco", "Composto", "Desça os halteres ao lado do peito e empurre de forma estável."),
    LibraryExercise("Supino declinado com barra", "Peito", "Barra e banco", "Composto", "Mantenha a posição estável no banco declinado."),
    LibraryExercise("Supino declinado com halteres", "Peito", "Halteres e banco", "Composto", "Controle a descida e mantenha os punhos alinhados."),
    LibraryExercise("Chest press", "Peito", "Máquina", "Composto", "Ajuste o banco e empurre as alças sem perder o controle."),
    LibraryExercise("Crucifixo reto com halteres", "Peito", "Halteres e banco", "Isolado", "Mantenha leve flexão nos cotovelos e abra os braços com controle."),
    LibraryExercise("Crucifixo inclinado com halteres", "Peito", "Halteres e banco", "Isolado", "Faça o movimento em arco sem transformar em supino."),
    LibraryExercise("Peck Deck", "Peito", "Máquina", "Isolado", "Aproxime os braços sem usar impulso."),
    LibraryExercise("Crossover polia alta", "Peito", "Polias", "Isolado", "Traga as mãos para baixo e à frente com controle."),
    LibraryExercise("Crossover polia média", "Peito", "Polias", "Isolado", "Aproxime as mãos à frente do tórax."),
    LibraryExercise("Crossover polia baixa", "Peito", "Polias", "Isolado", "Eleve os braços em arco até a frente do tórax."),
    LibraryExercise("Flexão de braço", "Peito", "Peso corporal", "Composto", "Mantenha o tronco alinhado durante todo o movimento."),
    LibraryExercise("Flexão inclinada", "Peito", "Peso corporal e apoio", "Composto", "Apoie as mãos em uma superfície firme e mantenha o corpo alinhado."),
    LibraryExercise("Flexão declinada", "Peito", "Peso corporal e apoio", "Composto", "Apoie os pés em superfície estável e controle a descida."),
    LibraryExercise("Pullover com halter", "Peito", "Halter", "Isolado", "Movimente o halter em arco mantendo o abdômen firme."),
    LibraryExercise("Puxada frontal aberta", "Costas", "Polia alta", "Composto", "Puxe em direção à parte superior do peito sem balançar o tronco."),
    LibraryExercise("Puxada frontal fechada", "Costas", "Polia alta", "Composto", "Puxe a alça em direção ao peito mantendo os cotovelos próximos."),
    LibraryExercise("Puxada frontal neutra", "Costas", "Polia alta", "Composto", "Mantenha punhos neutros e controle o retorno."),
    LibraryExercise("Puxada supinada", "Costas", "Polia alta", "Composto", "Use pegada supinada e evite compensar com o tronco."),
    LibraryExercise("Puxada unilateral", "Costas", "Polia", "Composto", "Puxe um braço por vez sem girar o tronco."),
    LibraryExercise("Barra fixa pronada", "Costas", "Barra fixa", "Composto", "Suba com controle e evite balanço excessivo."),
    LibraryExercise("Barra fixa supinada", "Costas", "Barra fixa", "Composto", "Mantenha o corpo estável durante a puxada."),
    LibraryExercise("Remada curvada com barra", "Costas", "Barra", "Composto", "Incline o tronco com coluna neutra e puxe a barra em direção ao abdômen."),
    LibraryExercise("Remada curvada com halteres", "Costas", "Halteres", "Composto", "Mantenha o tronco estável e conduza os cotovelos para trás."),
    LibraryExercise("Remada unilateral com halter", "Costas", "Halter", "Composto", "Apoie uma das mãos e puxe o halter em direção ao quadril."),
    LibraryExercise("Remada cavalinho", "Costas", "Barra T", "Composto", "Mantenha o tronco firme e puxe em direção ao abdômen."),
    LibraryExercise("Remada cavalinho articulada", "Costas", "Máquina", "Composto", "Ajuste o apoio e execute sem impulso."),
    LibraryExercise("Remada baixa com triângulo", "Costas", "Polia baixa", "Composto", "Puxe a alça em direção ao abdômen sem inclinar excessivamente o tronco."),
    LibraryExercise("Remada baixa aberta", "Costas", "Polia baixa", "Composto", "Puxe com cotovelos abertos e controle o retorno."),
    LibraryExercise("Remada baixa neutra", "Costas", "Polia baixa", "Composto", "Mantenha os punhos neutros e o tronco estável."),
    LibraryExercise("Remada articulada", "Costas", "Máquina", "Composto", "Ajuste o assento e puxe as alças com controle."),
    LibraryExercise("Remada com apoio no peito", "Costas", "Máquina ou banco", "Composto", "Mantenha o peito apoiado para reduzir balanço."),
    LibraryExercise("Pulldown braços estendidos", "Costas", "Polia alta", "Isolado", "Mantenha os cotovelos levemente flexionados e leve a barra até as coxas."),
    LibraryExercise("Pullover na máquina", "Costas", "Máquina", "Isolado", "Execute o arco de movimento sem tirar o tronco do apoio."),
    LibraryExercise("Encolhimento com barra", "Costas", "Barra", "Isolado", "Eleve os ombros verticalmente sem girá-los."),
    LibraryExercise("Encolhimento com halteres", "Costas", "Halteres", "Isolado", "Eleve e abaixe os ombros com controle."),
    LibraryExercise("Desenvolvimento com barra", "Ombros", "Barra", "Composto", "Empurre acima da cabeça mantendo abdômen firme."),
    LibraryExercise("Desenvolvimento com halteres", "Ombros", "Halteres", "Composto", "Empurre os halteres sem arquear excessivamente a lombar."),
    LibraryExercise("Desenvolvimento Arnold", "Ombros", "Halteres", "Composto", "Gire os halteres durante a subida de forma controlada."),
    LibraryExercise("Desenvolvimento na máquina", "Ombros", "Máquina", "Composto", "Ajuste o assento e empurre sem travar os cotovelos."),
    LibraryExercise("Desenvolvimento no Smith", "Ombros", "Smith", "Composto", "Mantenha a trajetória controlada e a postura estável."),
    LibraryExercise("Elevação lateral com halteres", "Ombros", "Halteres", "Isolado", "Eleve os braços até próximo da linha dos ombros sem impulso."),
    LibraryExercise("Elevação lateral na polia", "Ombros", "Polia", "Isolado", "Mantenha tensão constante durante a elevação."),
    LibraryExercise("Elevação lateral na máquina", "Ombros", "Máquina", "Isolado", "Ajuste os apoios e eleve os braços com controle."),
    LibraryExercise("Elevação lateral unilateral", "Ombros", "Halter ou polia", "Isolado", "Execute um lado por vez mantendo o tronco estável."),
    LibraryExercise("Elevação frontal com halteres", "Ombros", "Halteres", "Isolado", "Eleve os braços à frente sem balançar o corpo."),
    LibraryExercise("Elevação frontal com barra", "Ombros", "Barra", "Isolado", "Eleve a barra até a altura confortável dos ombros."),
    LibraryExercise("Elevação frontal na polia", "Ombros", "Polia baixa", "Isolado", "Mantenha tensão constante e controle a descida."),
    LibraryExercise("Crucifixo inverso com halteres", "Ombros", "Halteres", "Isolado", "Incline o tronco e abra os braços sem impulso."),
    LibraryExercise("Crucifixo inverso na máquina", "Ombros", "Máquina", "Isolado", "Mantenha o peito apoiado e abra os braços."),
    LibraryExercise("Crucifixo inverso na polia", "Ombros", "Polias", "Isolado", "Cruze os cabos e abra os braços na linha dos ombros."),
    LibraryExercise("Face Pull", "Ombros", "Polia e corda", "Isolado", "Puxe a corda em direção ao rosto com cotovelos elevados."),
    LibraryExercise("Remada alta com barra", "Ombros", "Barra", "Composto", "Puxe a barra mantendo-a próxima ao corpo e amplitude confortável."),
    LibraryExercise("Y-Raise", "Ombros", "Halteres ou banco", "Isolado", "Eleve os braços em formato de Y com carga leve e controle."),
    LibraryExercise("Rosca direta com barra reta", "Bíceps", "Barra", "Isolado", "Flexione os cotovelos sem balançar o tronco."),
    LibraryExercise("Rosca direta com barra W", "Bíceps", "Barra W", "Isolado", "Mantenha os cotovelos próximos ao corpo."),
    LibraryExercise("Rosca direta com halteres", "Bíceps", "Halteres", "Isolado", "Flexione os cotovelos mantendo os punhos estáveis."),
    LibraryExercise("Rosca alternada", "Bíceps", "Halteres", "Isolado", "Alterne os braços sem usar impulso."),
    LibraryExercise("Rosca martelo", "Bíceps", "Halteres", "Isolado", "Mantenha as palmas voltadas uma para a outra."),
    LibraryExercise("Rosca martelo cruzada", "Bíceps", "Halteres", "Isolado", "Leve o halter em direção ao ombro oposto."),
    LibraryExercise("Rosca Scott com barra", "Bíceps", "Barra e banco Scott", "Isolado", "Mantenha os braços apoiados e controle a extensão."),
    LibraryExercise("Rosca Scott com halteres", "Bíceps", "Halteres e banco Scott", "Isolado", "Execute sem tirar os braços do apoio."),
    LibraryExercise("Rosca Scott na máquina", "Bíceps", "Máquina", "Isolado", "Ajuste o banco e mantenha tensão constante."),
    LibraryExercise("Rosca concentrada", "Bíceps", "Halter", "Isolado", "Apoie o braço na coxa e flexione o cotovelo."),
    LibraryExercise("Rosca inclinada", "Bíceps", "Halteres e banco", "Isolado", "Mantenha os braços atrás do tronco e suba sem impulso."),
    LibraryExercise("Rosca na polia baixa", "Bíceps", "Polia baixa", "Isolado", "Flexione os cotovelos mantendo tensão no cabo."),
    LibraryExercise("Rosca na polia alta", "Bíceps", "Polia alta", "Isolado", "Flexione os cotovelos com os braços elevados."),
    LibraryExercise("Rosca Bayesian", "Bíceps", "Polia", "Isolado", "Posicione o braço ligeiramente atrás do tronco e flexione o cotovelo."),
    LibraryExercise("Rosca Spider", "Bíceps", "Halteres ou barra", "Isolado", "Apoie o peito no banco inclinado e flexione os cotovelos."),
    LibraryExercise("Rosca inversa", "Bíceps", "Barra", "Isolado", "Use pegada pronada e mantenha os punhos alinhados."),
    LibraryExercise("Rosca Zottman", "Bíceps", "Halteres", "Isolado", "Suba com pegada supinada e desça com pegada pronada."),
    LibraryExercise("Tríceps na polia com barra", "Tríceps", "Polia e barra", "Isolado", "Estenda os cotovelos mantendo-os próximos ao tronco."),
    LibraryExercise("Tríceps na polia com corda", "Tríceps", "Polia e corda", "Isolado", "Estenda os cotovelos e separe levemente as pontas da corda."),
    LibraryExercise("Tríceps unilateral na polia", "Tríceps", "Polia", "Isolado", "Estenda um braço por vez sem movimentar o ombro."),
    LibraryExercise("Tríceps testa com barra W", "Tríceps", "Barra W e banco", "Isolado", "Flexione os cotovelos levando a barra em direção à testa com controle."),
    LibraryExercise("Tríceps testa com halteres", "Tríceps", "Halteres e banco", "Isolado", "Mantenha os braços estáveis e flexione apenas os cotovelos."),
    LibraryExercise("Tríceps francês com halter", "Tríceps", "Halter", "Isolado", "Leve o halter atrás da cabeça e estenda os cotovelos."),
    LibraryExercise("Tríceps francês unilateral", "Tríceps", "Halter", "Isolado", "Execute um braço por vez mantendo o cotovelo estável."),
    LibraryExercise("Tríceps acima da cabeça na polia", "Tríceps", "Polia e corda", "Isolado", "Estenda os cotovelos acima da cabeça sem arquear a lombar."),
    LibraryExercise("Tríceps coice", "Tríceps", "Halter", "Isolado", "Mantenha o braço junto ao tronco e estenda o cotovelo."),
    LibraryExercise("Mergulho nas paralelas", "Tríceps", "Paralelas", "Composto", "Desça somente até uma amplitude confortável e suba com controle."),
    LibraryExercise("Supino fechado", "Tríceps", "Barra e banco", "Composto", "Use pegada próxima, sem exagerar na largura dos punhos."),
    LibraryExercise("Tríceps na máquina", "Tríceps", "Máquina", "Isolado", "Ajuste os apoios e estenda os cotovelos com controle."),
    LibraryExercise("Agachamento livre", "Quadríceps", "Barra", "Composto", "Desça mantendo os pés apoiados e a coluna em posição estável."),
    LibraryExercise("Agachamento frontal", "Quadríceps", "Barra", "Composto", "Mantenha o tronco ereto e os cotovelos elevados."),
    LibraryExercise("Agachamento no Smith", "Quadríceps", "Smith", "Composto", "Posicione os pés de forma confortável e controle a descida."),
    LibraryExercise("Agachamento sumô", "Quadríceps", "Halter ou barra", "Composto", "Use base ampla e acompanhe a direção dos pés com os joelhos."),
    LibraryExercise("Agachamento Hack", "Quadríceps", "Máquina", "Composto", "Mantenha as costas apoiadas e controle a amplitude."),
    LibraryExercise("Leg Press 45 graus", "Quadríceps", "Máquina", "Composto", "Desça sem arredondar a lombar e empurre sem travar os joelhos."),
    LibraryExercise("Leg Press horizontal", "Quadríceps", "Máquina", "Composto", "Mantenha os pés apoiados e controle a volta."),
    LibraryExercise("Cadeira extensora", "Quadríceps", "Máquina", "Isolado", "Estenda os joelhos com controle e ajuste o eixo da máquina."),
    LibraryExercise("Cadeira extensora unilateral", "Quadríceps", "Máquina", "Isolado", "Execute uma perna por vez sem girar o quadril."),
    LibraryExercise("Afundo com halteres", "Quadríceps", "Halteres", "Composto", "Dê um passo estável e desça mantendo equilíbrio."),
    LibraryExercise("Passada caminhando", "Quadríceps", "Peso corporal ou halteres", "Composto", "Alterne as pernas mantendo o tronco estável."),
    LibraryExercise("Agachamento búlgaro", "Quadríceps", "Halteres ou peso corporal", "Composto", "Apoie o pé traseiro e desça com equilíbrio."),
    LibraryExercise("Step-up", "Quadríceps", "Caixa ou banco", "Composto", "Suba em apoio firme sem impulsionar excessivamente com a perna de trás."),
    LibraryExercise("Sissy squat", "Quadríceps", "Peso corporal ou máquina", "Isolado", "Use apoio e amplitude confortável, mantendo o movimento controlado."),
    LibraryExercise("Belt squat", "Quadríceps", "Máquina", "Composto", "Mantenha o tronco estável e controle a descida."),
    LibraryExercise("Agachamento goblet", "Quadríceps", "Halter", "Composto", "Segure o halter junto ao peito e mantenha os pés apoiados."),
    LibraryExercise("Mesa flexora", "Posterior de coxa", "Máquina", "Isolado", "Flexione os joelhos sem tirar o quadril do apoio."),
    LibraryExercise("Cadeira flexora", "Posterior de coxa", "Máquina", "Isolado", "Ajuste o eixo e flexione os joelhos com controle."),
    LibraryExercise("Flexora unilateral", "Posterior de coxa", "Máquina", "Isolado", "Execute uma perna por vez sem girar o quadril."),
    LibraryExercise("Flexora em pé", "Posterior de coxa", "Máquina", "Isolado", "Flexione o joelho mantendo o tronco estável."),
    LibraryExercise("Levantamento terra romeno", "Posterior de coxa", "Barra", "Composto", "Leve o quadril para trás mantendo a coluna neutra e a barra próxima às pernas."),
    LibraryExercise("Stiff com halteres", "Posterior de coxa", "Halteres", "Composto", "Desça os halteres próximos às pernas mantendo o quadril para trás."),
    LibraryExercise("Terra convencional", "Posterior de coxa", "Barra", "Composto", "Mantenha a barra próxima ao corpo e levante com postura estável."),
    LibraryExercise("Terra sumô", "Posterior de coxa", "Barra", "Composto", "Use base ampla e mantenha a barra próxima ao corpo."),
    LibraryExercise("Good Morning", "Posterior de coxa", "Barra", "Composto", "Incline o quadril para trás mantendo a coluna neutra."),
    LibraryExercise("Nordic Curl", "Posterior de coxa", "Peso corporal", "Isolado", "Use apoio para controlar a descida e adapte a amplitude."),
    LibraryExercise("Pull-through", "Posterior de coxa", "Polia", "Composto", "Leve o quadril para trás e estenda-o sem hiperestender a lombar."),
    LibraryExercise("Elevação pélvica com barra", "Glúteos", "Barra e banco", "Composto", "Eleve o quadril até alinhar o tronco sem hiperestender a lombar."),
    LibraryExercise("Elevação pélvica na máquina", "Glúteos", "Máquina", "Composto", "Ajuste o apoio e estenda o quadril com controle."),
    LibraryExercise("Elevação pélvica unilateral", "Glúteos", "Peso corporal", "Composto", "Eleve o quadril mantendo a pelve nivelada."),
    LibraryExercise("Glute Bridge", "Glúteos", "Peso corporal ou barra", "Composto", "Eleve o quadril contraindo os glúteos."),
    LibraryExercise("Coice na polia", "Glúteos", "Polia", "Isolado", "Estenda o quadril sem girar a pelve."),
    LibraryExercise("Coice na máquina", "Glúteos", "Máquina", "Isolado", "Empurre o apoio para trás com controle."),
    LibraryExercise("Abdução de quadril na máquina", "Glúteos", "Máquina", "Isolado", "Afaste os joelhos sem usar impulso."),
    LibraryExercise("Abdução de quadril na polia", "Glúteos", "Polia", "Isolado", "Afaste a perna lateralmente mantendo o tronco estável."),
    LibraryExercise("Pull-through na polia", "Glúteos", "Polia", "Composto", "Estenda o quadril mantendo a coluna neutra."),
    LibraryExercise("Panturrilha em pé", "Panturrilhas", "Máquina", "Isolado", "Eleve os calcanhares e desça com amplitude confortável."),
    LibraryExercise("Panturrilha sentada", "Panturrilhas", "Máquina", "Isolado", "Mantenha os joelhos apoiados e movimente os tornozelos."),
    LibraryExercise("Panturrilha no Leg Press", "Panturrilhas", "Leg Press", "Isolado", "Use a ponta dos pés na plataforma e controle a amplitude."),
    LibraryExercise("Panturrilha unilateral em pé", "Panturrilhas", "Peso corporal ou halter", "Isolado", "Execute um lado por vez com apoio para equilíbrio."),
    LibraryExercise("Panturrilha no Smith", "Panturrilhas", "Smith", "Isolado", "Mantenha a base estável e movimente os tornozelos."),
    LibraryExercise("Panturrilha donkey", "Panturrilhas", "Máquina", "Isolado", "Incline o tronco no apoio e eleve os calcanhares."),
    LibraryExercise("Abdominal tradicional", "Abdômen", "Peso corporal", "Isolado", "Flexione o tronco sem puxar a cabeça com as mãos."),
    LibraryExercise("Abdominal na polia", "Abdômen", "Polia", "Isolado", "Flexione o tronco aproximando as costelas da pelve."),
    LibraryExercise("Abdominal na máquina", "Abdômen", "Máquina", "Isolado", "Ajuste os apoios e flexione o tronco com controle."),
    LibraryExercise("Elevação de pernas", "Abdômen", "Peso corporal", "Isolado", "Eleve as pernas sem balançar o tronco."),
    LibraryExercise("Elevação de joelhos na barra", "Abdômen", "Barra fixa", "Isolado", "Eleve os joelhos mantendo o corpo estável."),
    LibraryExercise("Abdominal bicicleta", "Abdômen", "Peso corporal", "Isolado", "Alterne cotovelo e joelho sem puxar o pescoço."),
    LibraryExercise("Prancha abdominal", "Abdômen", "Peso corporal", "Isométrico", "Mantenha o corpo alinhado e contraia o abdômen."),
    LibraryExercise("Prancha lateral", "Abdômen", "Peso corporal", "Isométrico", "Mantenha quadril elevado e tronco alinhado."),
    LibraryExercise("Russian Twist", "Abdômen", "Peso corporal ou anilha", "Isolado", "Gire o tronco de forma controlada sem forçar a lombar."),
    LibraryExercise("Abdominal reverso", "Abdômen", "Peso corporal", "Isolado", "Aproxime a pelve do tronco sem embalar as pernas."),
    LibraryExercise("Ab Wheel", "Abdômen", "Roda abdominal", "Isolado", "Avance apenas até onde consiga manter o tronco firme."),
    LibraryExercise("Woodchopper na polia", "Abdômen", "Polia", "Isolado", "Gire o tronco de forma controlada acompanhando o cabo."),
    LibraryExercise("Pallof Press", "Abdômen", "Polia ou elástico", "Isométrico", "Estenda os braços resistindo à rotação do tronco."),
    LibraryExercise("Rosca de punho com barra", "Antebraços", "Barra", "Isolado", "Flexione os punhos mantendo os antebraços apoiados."),
    LibraryExercise("Rosca de punho com halteres", "Antebraços", "Halteres", "Isolado", "Execute a flexão dos punhos com amplitude controlada."),
    LibraryExercise("Rosca de punho inversa", "Antebraços", "Barra ou halteres", "Isolado", "Estenda os punhos sem movimentar os cotovelos."),
    LibraryExercise("Rosca inversa com barra", "Antebraços", "Barra", "Isolado", "Use pegada pronada e flexione os cotovelos com controle."),
    LibraryExercise("Farmer's Walk", "Antebraços", "Halteres", "Funcional", "Caminhe com postura alta e carga estável nas mãos."),
    LibraryExercise("Dead Hang", "Antebraços", "Barra fixa", "Isométrico", "Sustente-se na barra por um período confortável."),
    LibraryExercise("Extensão lombar", "Lombar", "Banco romano", "Isolado", "Estenda o quadril mantendo a coluna em posição neutra."),
    LibraryExercise("Hiperextensão lombar", "Lombar", "Banco romano", "Isolado", "Execute a extensão sem ultrapassar a posição neutra."),
    LibraryExercise("Superman", "Lombar", "Peso corporal", "Isométrico", "Eleve braços e pernas de forma leve e controlada."),
    LibraryExercise("Bird Dog", "Lombar", "Peso corporal", "Estabilidade", "Estenda braço e perna opostos sem girar a pelve."),
    LibraryExercise("Levantamento terra", "Lombar", "Barra", "Composto", "Mantenha a coluna neutra e a barra próxima ao corpo."),
    LibraryExercise("Kettlebell Swing", "Corpo inteiro", "Kettlebell", "Funcional", "Gere o movimento pelo quadril mantendo o tronco firme."),
    LibraryExercise("Thruster", "Corpo inteiro", "Barra ou halteres", "Composto", "Combine agachamento e desenvolvimento com controle."),
    LibraryExercise("Push Press", "Corpo inteiro", "Barra", "Composto", "Use leve impulso das pernas para auxiliar a subida da barra."),
    LibraryExercise("Burpee", "Corpo inteiro", "Peso corporal", "Funcional", "Execute as transições com controle e adapte o ritmo.")
)

internal fun libraryCategories(): List<String> =
    listOf("Todos") + exerciseLibrary.map { it.muscle }.distinct()

@Composable
internal fun ExerciseLibraryPage(
    canAdd: Boolean,
    onBack: () -> Unit,
    onSelect: (LibraryExercise) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Todos") }
    var selected by remember { mutableStateOf<LibraryExercise?>(null) }
    val filtered = remember(query, category) {
        exerciseLibrary.filter { item ->
            (category == "Todos" || item.muscle == category) &&
                (query.isBlank() || item.name.contains(query, true) ||
                    item.muscle.contains(query, true) || item.equipment.contains(query, true))
        }.sortedBy { it.name.lowercase() }
    }

    Column(modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Voltar", tint = Color.White) }
            Column(Modifier.weight(1f)) {
                Text("Biblioteca", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text(exerciseLibrary.size.toString() + " exercícios disponíveis", color = Color(0xFF999999), fontSize = 11.sp)
            }
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            leadingIcon = { Icon(Icons.Filled.Search, null, tint = Color(0xFF999999)) },
            placeholder = { Text("Buscar exercício ou equipamento") },
            shape = RoundedCornerShape(12.dp)
        )
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            libraryCategories().forEach { item ->
                FilterChip(
                    selected = category == item,
                    onClick = { category = item },
                    label = { Text(item) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color.White,
                        selectedLabelColor = Color.Black,
                        labelColor = Color(0xFFBBBBBB)
                    )
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(filtered.size.toString() + " resultados", color = Color(0xFF999999), fontSize = 10.sp)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
            items(filtered, key = { it.muscle + ":" + it.name }) { item ->
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF191919)), shape = RoundedCornerShape(13.dp)) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(item.name, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text(item.muscle + " · " + item.equipment, color = Color(0xFF999999), fontSize = 10.sp)
                            Text(item.type, color = Color(0xFFBBBBBB), fontSize = 9.sp)
                        }
                        if (canAdd) {
                            TextButton(onClick = { onSelect(item) }) { Text("Adicionar", color = Color.White) }
                        } else {
                            TextButton(onClick = { selected = item }) { Text("Detalhes", color = Color.White) }
                        }
                    }
                }
            }
            if (filtered.isEmpty()) item {
                Text("Nenhum exercício encontrado. Tente outro termo ou categoria.", color = Color(0xFF999999), modifier = Modifier.padding(16.dp))
            }
        }
    }

    selected?.let { item ->
        AlertDialog(
            onDismissRequest = { selected = null },
            containerColor = Color(0xFF191919),
            title = { Text(item.name, color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("Grupo: " + item.muscle, color = Color(0xFFBBBBBB))
                    Text("Equipamento: " + item.equipment, color = Color(0xFFBBBBBB))
                    Text("Tipo: " + item.type, color = Color(0xFFBBBBBB))
                    Text(item.instructions, color = Color(0xFFDDDDDD))
                }
            },
            confirmButton = { TextButton(onClick = { selected = null }) { Text("Fechar", color = Color.White) } }
        )
    }
}

internal fun allLibraryExercises(): List<LibraryExercise> = exerciseLibrary
