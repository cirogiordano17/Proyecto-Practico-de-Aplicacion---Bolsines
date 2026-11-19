#!/usr/bin/env python3
"""Inventario de clases del backend para verificar la consistencia con los diagramas.

Recorre las clases Java de ``backend/src/main/java`` y genera un documento
Markdown con, por cada clase, sus atributos (nombre y tipo) y sus métodos
(parámetros con tipo y tipo de retorno), cada uno con un link a la línea del
código donde está declarado. Incluye los getters, setters y constructores que
genera Lombok y los accesores implícitos de los ``record``.

Uso (desde la raíz del repositorio):

    python scripts/inventario_clases.py
    python scripts/inventario_clases.py --github      # links a GitHub (rama actual)
    python scripts/inventario_clases.py --salida otro.md

Sin dependencias externas: solo la biblioteca estándar de Python 3.
"""

from __future__ import annotations

import argparse
import re
import subprocess
from dataclasses import dataclass, field
from pathlib import Path

RAIZ = Path(__file__).resolve().parent.parent
FUENTES = RAIZ / "backend" / "src" / "main" / "java"
SALIDA_POR_DEFECTO = RAIZ / "docs" / "inventario-clases.md"

# Clases que figuran en las vistas estáticas de la 1ra y la 2da entrega. Se
# listan primero, en este orden; el resto es infraestructura (D-23).
CLASES_DE_LOS_DIAGRAMAS = [
    "InterfazConsultarSeguimientoBolsines",
    "GestorConsultarSeguimientoBolsines",
    "IAdaptadorGPS",
    "AdaptadorXTR4500L",
    "AdaptadorNavTrackQX7A",
    "AdaptadorGeoPulseMTR900",
    "ServicioModeloXTR4500L",
    "ServicioModeloNavTrackQX7A",
    "ServicioModeloGeoPulseMTR900",
    "InterfazGoogleMaps",
    "InterfazCUNotificarUbicacionBolsin",
    "Sesion",
    "Usuario",
    "Empleado",
    "Rol",
    "ComisionMedica",
    "Bolsin",
    "Remito",
    "CambioEstadoBolsin",
    "Estado",
]

MODIFICADORES = {
    "public", "protected", "private", "static", "final", "abstract", "transient",
    "volatile", "synchronized", "native", "default", "strictfp", "sealed", "non-sealed",
}
VISIBILIDAD = {"public": "+", "protected": "#", "private": "-"}
TIPOS = ("class", "interface", "enum", "record")


# ----------------------------------------------------------------------------
# Modelo del inventario
# ----------------------------------------------------------------------------

@dataclass
class Atributo:
    nombre: str
    tipo: str
    visibilidad: str
    estatico: bool
    linea: int


@dataclass
class Metodo:
    nombre: str
    parametros: list[tuple[str, str]]
    retorno: str | None  # None en los constructores
    visibilidad: str
    estatico: bool
    linea: int
    origen: str = ""  # "Lombok", "record" o vacío si está escrito en el código


@dataclass
class Tipo:
    nombre: str
    especie: str  # class, interface, enum, record
    paquete: str
    archivo: Path
    linea: int
    anotaciones: set[str] = field(default_factory=set)
    atributos: list[Atributo] = field(default_factory=list)
    metodos: list[Metodo] = field(default_factory=list)
    constantes_enum: list[tuple[str, int]] = field(default_factory=list)
    componentes_record: list[tuple[str, str]] = field(default_factory=list)
    implementa: str = ""

    @property
    def nombre_simple(self) -> str:
        return self.nombre.split(".")[-1]


# ----------------------------------------------------------------------------
# Lectura del código
# ----------------------------------------------------------------------------

def limpiar(codigo: str) -> str:
    """Reemplaza comentarios y el contenido de cadenas por espacios (conserva líneas y posiciones)."""
    salida = []
    i, n = 0, len(codigo)
    while i < n:
        c = codigo[i]
        if codigo.startswith("//", i):
            fin = codigo.find("\n", i)
            fin = n if fin == -1 else fin
            salida.append(" " * (fin - i))
            i = fin
        elif codigo.startswith("/*", i):
            fin = codigo.find("*/", i + 2)
            fin = n if fin == -1 else fin + 2
            salida.append("".join(ch if ch == "\n" else " " for ch in codigo[i:fin]))
            i = fin
        elif codigo.startswith('"""', i):
            fin = codigo.find('"""', i + 3)
            fin = n if fin == -1 else fin + 3
            salida.append('"' + "".join(ch if ch == "\n" else " " for ch in codigo[i + 1:fin - 1]) + '"')
            i = fin
        elif c in "\"'":
            j = i + 1
            while j < n and codigo[j] != c:
                j += 2 if codigo[j] == "\\" else 1
            salida.append(c + " " * (j - i - 1) + c)
            i = j + 1
        else:
            salida.append(c)
            i += 1
    return "".join(salida)


def quitar_anotaciones(texto: str) -> tuple[str, set[str]]:
    """Reemplaza las anotaciones por espacios y devuelve sus nombres simples."""
    nombres: set[str] = set()
    caracteres = list(texto)
    i = 0
    while i < len(texto):
        if texto[i] == "@" and not texto.startswith("@interface", i):
            m = re.match(r"@([\w.]+)", texto[i:])
            if m:
                fin = i + m.end()
                nombres.add(m.group(1).split(".")[-1])
                k = fin
                while k < len(texto) and texto[k].isspace():
                    k += 1
                if k < len(texto) and texto[k] == "(":
                    profundidad = 0
                    while k < len(texto):
                        profundidad += texto[k] == "("
                        profundidad -= texto[k] == ")"
                        k += 1
                        if profundidad == 0:
                            break
                    fin = k
                for p in range(i, fin):
                    if caracteres[p] != "\n":
                        caracteres[p] = " "
                i = fin
                continue
        i += 1
    return "".join(caracteres), nombres


def dividir_nivel_cero(texto: str, separador: str = ",") -> list[str]:
    """Divide por el separador ignorando los que están dentro de <>, () o []."""
    partes, actual, profundidad = [], [], 0
    for c in texto:
        if c in "<([{":
            profundidad += 1
        elif c in ">)]}":
            profundidad -= 1
        if c == separador and profundidad == 0:
            partes.append("".join(actual))
            actual = []
        else:
            actual.append(c)
    if "".join(actual).strip():
        partes.append("".join(actual))
    return partes


def separar_modificadores(texto: str) -> tuple[list[str], str]:
    palabras = texto.split()
    modificadores = []
    while palabras and palabras[0] in MODIFICADORES:
        modificadores.append(palabras.pop(0))
    return modificadores, " ".join(palabras)


def normalizar_tipo(tipo: str) -> str:
    tipo = re.sub(r"\s+", " ", tipo).strip()
    tipo = re.sub(r"\s*([<>,\[\]])\s*", r"\1", tipo)
    return tipo.replace(",", ", ")


def parsear_parametros(texto: str) -> list[tuple[str, str]]:
    parametros = []
    for parte in dividir_nivel_cero(texto):
        parte, _ = quitar_anotaciones(parte)
        parte = re.sub(r"\bfinal\b", " ", parte).strip()
        if not parte:
            continue
        m = re.match(r"(.+?)\s*(\.\.\.)?\s*(\w+)$", parte, re.S)
        if m:
            tipo = normalizar_tipo(m.group(1)) + ("..." if m.group(2) else "")
            parametros.append((m.group(3), tipo))
    return parametros


def visibilidad_de(modificadores: list[str], en_interfaz: bool) -> str:
    for m in modificadores:
        if m in VISIBILIDAD:
            return VISIBILIDAD[m]
    return "+" if en_interfaz else "~"


class LectorJava:
    """Recorre un archivo Java nivel por nivel de llaves y arma los tipos declarados."""

    def __init__(self, archivo: Path):
        self.archivo = archivo
        self.texto = limpiar(archivo.read_text(encoding="utf-8"))
        self.lineas = self._numeros_de_linea()
        m = re.search(r"^\s*package\s+([\w.]+)\s*;", self.texto, re.M)
        self.paquete = m.group(1) if m else ""
        self.tipos: list[Tipo] = []

    def _numeros_de_linea(self) -> list[int]:
        lineas, actual = [], 1
        for c in self.texto:
            lineas.append(actual)
            actual += c == "\n"
        return lineas

    def leer(self) -> list[Tipo]:
        self._leer_cuerpo(0, len(self.texto), contenedor=None)
        return self.tipos

    def _fin_de_bloque(self, apertura: int) -> int:
        """Índice siguiente a la llave que cierra la abierta en ``apertura``."""
        profundidad = 0
        for i in range(apertura, len(self.texto)):
            profundidad += self.texto[i] == "{"
            profundidad -= self.texto[i] == "}"
            if profundidad == 0:
                return i + 1
        return len(self.texto)

    def _leer_cuerpo(self, inicio: int, fin: int, contenedor: Tipo | None) -> None:
        i = inicio
        encabezado_inicio = inicio
        parentesis = 0
        esperando_constantes = contenedor is not None and contenedor.especie == "enum"
        while i < fin:
            c = self.texto[i]
            if c == "(":
                parentesis += 1
            elif c == ")":
                parentesis -= 1
            elif parentesis == 0 and esperando_constantes and c in ";}":
                self._constantes_enum(contenedor, encabezado_inicio, i)
                esperando_constantes = False
                encabezado_inicio = i + 1
                if c == "}":
                    return
            elif parentesis == 0 and c == ";":
                self._miembro(contenedor, encabezado_inicio, i, con_cuerpo=False)
                encabezado_inicio = i + 1
            elif parentesis == 0 and c == "{":
                cierre = self._fin_de_bloque(i)
                encabezado = self.texto[encabezado_inicio:i]
                sin_anotaciones, _ = quitar_anotaciones(encabezado)
                tiene_igual = "=" in dividir_nivel_cero(sin_anotaciones, "(")[0]
                if esperando_constantes:
                    # cuerpo de una constante del enum
                    i = cierre
                    continue
                if tiene_igual and "(" not in sin_anotaciones.split("=")[0]:
                    # inicializador de un atributo con llaves: sigue hasta el ';'
                    i = cierre
                    continue
                tipo = self._declaracion_de_tipo(contenedor, encabezado_inicio, i)
                if tipo is not None:
                    self._leer_cuerpo(i + 1, cierre - 1, contenedor=tipo)
                else:
                    self._miembro(contenedor, encabezado_inicio, i, con_cuerpo=True)
                i = cierre
                encabezado_inicio = i
                continue
            elif parentesis == 0 and c == "}":
                return
            i += 1
        if esperando_constantes:
            # enum sin ';' después de los valores: el cuerpo termina con ellos
            self._constantes_enum(contenedor, encabezado_inicio, fin)

    def _linea_de(self, desde: int, nombre: str, hasta: int) -> int:
        m = re.search(r"\b" + re.escape(nombre) + r"\b", self.texto[desde:hasta])
        return self.lineas[desde + m.start()] if m else self.lineas[desde]

    def _declaracion_de_tipo(self, contenedor: Tipo | None, inicio: int, fin: int) -> Tipo | None:
        encabezado, anotaciones = quitar_anotaciones(self.texto[inicio:fin])
        m = re.search(r"\b(class|interface|enum|record)\s+(\w+)", encabezado)
        if not m or "(" in encabezado[:m.start()]:
            return None
        nombre = m.group(2) if contenedor is None else f"{contenedor.nombre}.{m.group(2)}"
        tipo = Tipo(nombre, m.group(1), self.paquete, self.archivo,
                    self._linea_de(inicio, m.group(2), fin), anotaciones)
        resto = encabezado[m.end():]
        if tipo.especie == "record":
            componentes = re.match(r"\s*(?:<[^>]*>)?\s*\((.*)\)", resto, re.S)
            if componentes:
                tipo.componentes_record = parsear_parametros(componentes.group(1))
                for nombre_comp, tipo_comp in tipo.componentes_record:
                    linea = self._linea_de(inicio, nombre_comp, fin)
                    tipo.atributos.append(Atributo(nombre_comp, tipo_comp, "-", False, linea))
                    tipo.metodos.append(Metodo(nombre_comp, [], tipo_comp, "+", False, linea, "record"))
        relacion = re.search(r"\b(extends|implements)\s+(.+)$", resto, re.S)
        if relacion:
            tipo.implementa = normalizar_tipo(relacion.group(0))
        self.tipos.append(tipo)
        return tipo

    def _constantes_enum(self, tipo: Tipo, inicio: int, fin: int) -> None:
        texto, _ = quitar_anotaciones(self.texto[inicio:fin])
        for parte in dividir_nivel_cero(texto):
            m = re.match(r"\s*(\w+)", parte)
            if m:
                tipo.constantes_enum.append((m.group(1), self._linea_de(inicio, m.group(1), fin)))

    def _miembro(self, tipo: Tipo | None, inicio: int, fin: int, con_cuerpo: bool) -> None:
        if tipo is None:
            return  # package, import o algo fuera de un tipo
        crudo = self.texto[inicio:fin]
        encabezado, anotaciones = quitar_anotaciones(crudo)
        if not encabezado.strip() or encabezado.strip() == "static":
            return  # bloque inicializador
        antes_del_igual = dividir_nivel_cero(encabezado, "=")[0]
        en_interfaz = tipo.especie == "interface"
        if "(" in antes_del_igual:
            self._metodo(tipo, inicio, fin, encabezado, en_interfaz)
        else:
            self._atributos(tipo, inicio, fin, encabezado, anotaciones, en_interfaz)

    def _metodo(self, tipo: Tipo, inicio: int, fin: int, encabezado: str, en_interfaz: bool) -> None:
        encabezado = re.sub(r"\bthrows\b.*$", "", encabezado, flags=re.S).strip()
        m = re.match(r"(.*?)(\w+)\s*\((.*)\)\s*$", encabezado, re.S)
        if not m:
            return
        modificadores, retorno = separar_modificadores(m.group(1))
        retorno = re.sub(r"^<[^>]*>\s*", "", retorno).strip()
        nombre = m.group(2)
        es_constructor = not retorno and nombre == tipo.nombre_simple
        tipo.metodos.append(Metodo(
            nombre=nombre,
            parametros=parsear_parametros(m.group(3)),
            retorno=None if es_constructor else normalizar_tipo(retorno or "void"),
            visibilidad=visibilidad_de(modificadores, en_interfaz),
            estatico="static" in modificadores,
            linea=self._linea_de(inicio, nombre, fin),
        ))

    def _atributos(self, tipo: Tipo, inicio: int, fin: int, encabezado: str,
                   anotaciones: set[str], en_interfaz: bool) -> None:
        modificadores, declaracion = separar_modificadores(encabezado)
        variables = dividir_nivel_cero(declaracion)
        if not variables:
            return
        primera = dividir_nivel_cero(variables[0], "=")[0].strip()
        m = re.match(r"(.+?)\s+(\w+)\s*((?:\[\s*\])*)$", primera, re.S)
        if not m:
            return
        tipo_base = normalizar_tipo(m.group(1))
        nombres = [(m.group(2), m.group(3))]
        for otra in variables[1:]:
            mo = re.match(r"\s*(\w+)\s*((?:\[\s*\])*)", dividir_nivel_cero(otra, "=")[0])
            if mo:
                nombres.append((mo.group(1), mo.group(2)))
        estatico = "static" in modificadores or en_interfaz
        for nombre, corchetes in nombres:
            linea = self._linea_de(inicio, nombre, fin)
            tipo.atributos.append(Atributo(nombre, tipo_base + corchetes.replace(" ", ""),
                                           visibilidad_de(modificadores, en_interfaz), estatico, linea))
            if not estatico:
                self._lombok_de_atributo(tipo, nombre, tipo_base + corchetes, anotaciones, linea)

    def _lombok_de_atributo(self, tipo: Tipo, nombre: str, tipo_atributo: str,
                            anotaciones: set[str], linea: int) -> None:
        if "Getter" in anotaciones:
            agregar_getter(tipo, nombre, tipo_atributo, linea)
        if "Setter" in anotaciones:
            agregar_setter(tipo, nombre, tipo_atributo, linea)


# ----------------------------------------------------------------------------
# Lombok
# ----------------------------------------------------------------------------

def nombre_accesor(prefijo: str, nombre: str) -> str:
    return prefijo + nombre[0].upper() + nombre[1:]


def tiene_metodo(tipo: Tipo, nombre: str, cantidad_parametros: int) -> bool:
    return any(m.nombre == nombre and len(m.parametros) == cantidad_parametros for m in tipo.metodos)


def agregar_getter(tipo: Tipo, nombre: str, tipo_atributo: str, linea: int) -> None:
    accesor = nombre_accesor("is" if tipo_atributo == "boolean" else "get", nombre)
    if not tiene_metodo(tipo, accesor, 0):
        tipo.metodos.append(Metodo(accesor, [], tipo_atributo, "+", False, linea, "Lombok"))


def agregar_setter(tipo: Tipo, nombre: str, tipo_atributo: str, linea: int) -> None:
    accesor = nombre_accesor("set", nombre)
    if not tiene_metodo(tipo, accesor, 1):
        tipo.metodos.append(Metodo(accesor, [(nombre, tipo_atributo)], "void", "+", False, linea, "Lombok"))


def completar_lombok(tipo: Tipo) -> None:
    anot = tipo.anotaciones
    instancia = [a for a in tipo.atributos if not a.estatico]
    if tipo.especie == "record":
        return
    if anot & {"Getter", "Data", "Value"}:
        for a in instancia:
            agregar_getter(tipo, a.nombre, a.tipo, a.linea)
    if anot & {"Setter", "Data"}:
        for a in instancia:
            agregar_setter(tipo, a.nombre, a.tipo, a.linea)
    if "NoArgsConstructor" in anot and not tiene_metodo(tipo, tipo.nombre_simple, 0):
        tipo.metodos.append(Metodo(tipo.nombre_simple, [], None, "+", False, tipo.linea, "Lombok"))
    if "AllArgsConstructor" in anot:
        parametros = [(a.nombre, a.tipo) for a in instancia]
        if not tiene_metodo(tipo, tipo.nombre_simple, len(parametros)):
            tipo.metodos.append(Metodo(tipo.nombre_simple, parametros, None, "+", False, tipo.linea, "Lombok"))


# ----------------------------------------------------------------------------
# Salida Markdown
# ----------------------------------------------------------------------------

def ancla(tipo: Tipo) -> str:
    return re.sub(r"[^a-z0-9-]", "", tipo.nombre.lower().replace(".", "-"))


def estereotipo(tipo: Tipo) -> str:
    if tipo.especie == "interface":
        return "Interface"
    if "Entity" in tipo.anotaciones:
        return "Entity"
    if "RestController" in tipo.anotaciones:
        return "Boundary"
    nombre = tipo.nombre_simple
    if nombre.startswith("Gestor"):
        return "Control"
    if nombre.startswith("Adaptador"):
        return "Adapter"
    if tipo.especie in ("record", "enum"):
        return tipo.especie
    return ""


def firma(metodo: Metodo) -> str:
    parametros = ", ".join(f"{n}: {t}" for n, t in metodo.parametros)
    texto = f"{metodo.nombre}({parametros})"
    return texto if metodo.retorno is None else f"{texto}: {metodo.retorno}"


def celda(texto: str) -> str:
    return texto.replace("|", "\\|")


class Enlazador:
    def __init__(self, salida: Path, github: str | None):
        self.salida = salida
        self.github = github

    def __call__(self, archivo: Path, linea: int) -> str:
        relativo = archivo.relative_to(RAIZ).as_posix()
        if self.github:
            return f"{self.github}/{relativo}#L{linea}"
        desde = Path(*[".."] * len(self.salida.parent.relative_to(RAIZ).parts))
        return f"{(desde / relativo).as_posix()}#L{linea}"


def seccion_de_tipo(tipo: Tipo, enlace: Enlazador) -> list[str]:
    nombre_archivo = tipo.archivo.name
    est = estereotipo(tipo)
    titulo = f"### {tipo.nombre}" + (f" «{est}»" if est else "")
    lineas = [
        f'<a id="{ancla(tipo)}"></a>',
        titulo,
        "",
        f"`{tipo.paquete}` · {tipo.especie} · [{nombre_archivo}:{tipo.linea}]({enlace(tipo.archivo, tipo.linea)})"
        + (f" · `{celda(tipo.implementa)}`" if tipo.implementa else ""),
        "",
    ]
    if tipo.constantes_enum:
        valores = ", ".join(f"[`{n}`]({enlace(tipo.archivo, l)})" for n, l in tipo.constantes_enum)
        lineas += [f"**Valores:** {valores}", ""]

    instancia = [a for a in tipo.atributos if not a.estatico]
    constantes = [a for a in tipo.atributos if a.estatico]
    if instancia:
        lineas += ["**Atributos**", "", "| Vis. | Atributo | Tipo | Código |", "| :-: | --- | --- | --- |"]
        for a in instancia:
            lineas.append(f"| {a.visibilidad} | `{a.nombre}` | `{celda(a.tipo)}` | "
                          f"[L{a.linea}]({enlace(tipo.archivo, a.linea)}) |")
        lineas.append("")

    metodos = sorted(tipo.metodos, key=lambda m: (m.retorno is not None, m.origen != "", m.linea))
    if metodos:
        lineas += ["**Métodos**", "",
                   "| Vis. | Método | Parámetros | Retorno | Código |",
                   "| :-: | --- | --- | --- | --- |"]
        for m in metodos:
            parametros = ", ".join(f"`{n}: {celda(t)}`" for n, t in m.parametros) or "—"
            retorno = "*(constructor)*" if m.retorno is None else f"`{celda(m.retorno)}`"
            nombre = f"`{m.nombre}`" + (" *(static)*" if m.estatico else "")
            origen = f" *({m.origen})*" if m.origen else ""
            lineas.append(f"| {m.visibilidad} | {nombre} | {parametros} | {retorno} | "
                          f"[L{m.linea}]({enlace(tipo.archivo, m.linea)}){origen} |")
        lineas.append("")

    if constantes:
        lineas += ["<details><summary>Constantes (static)</summary>", "",
                   "| Vis. | Constante | Tipo | Código |", "| :-: | --- | --- | --- |"]
        for a in constantes:
            lineas.append(f"| {a.visibilidad} | `{a.nombre}` | `{celda(a.tipo)}` | "
                          f"[L{a.linea}]({enlace(tipo.archivo, a.linea)}) |")
        lineas += ["", "</details>", ""]

    if not (instancia or metodos or constantes or tipo.constantes_enum):
        lineas += ["*Sin miembros declarados.*", ""]
    return lineas


def indice(titulo: str, tipos: list[Tipo]) -> list[str]:
    lineas = [f"**{titulo}**", ""]
    for t in tipos:
        est = estereotipo(t)
        lineas.append(f"- [{t.nombre}](#{ancla(t)})" + (f" «{est}»" if est else ""))
    return lineas + [""]


def generar(tipos: list[Tipo], enlace: Enlazador) -> str:
    por_nombre = {t.nombre: t for t in tipos}
    de_diagrama = [por_nombre[n] for n in CLASES_DE_LOS_DIAGRAMAS if n in por_nombre]
    del_diagrama_y_anidadas = [t for t in tipos
                              if t.nombre.split(".")[0] in CLASES_DE_LOS_DIAGRAMAS and t not in de_diagrama]
    resto = sorted((t for t in tipos if t not in de_diagrama and t not in del_diagrama_y_anidadas),
                   key=lambda t: (t.paquete, t.nombre))

    lineas = [
        "# Inventario de clases del backend",
        "",
        "Generado por `scripts/inventario_clases.py` a partir de `backend/src/main/java`. "
        "No se edita a mano: se vuelve a generar después de cambiar el código.",
        "",
        "Cada atributo y cada método tiene un link a la línea donde está declarado. "
        "Visibilidad en notación UML: `+` pública, `-` privada, `#` protegida, `~` de paquete. "
        "Los métodos marcados *(Lombok)* los genera Lombok a partir de la anotación de la clase "
        "o del atributo (el link lleva al atributo); los marcados *(record)* son los accesores "
        "implícitos de un `record`.",
        "",
        "## Índice",
        "",
    ]
    lineas += indice("Clases de los diagramas (1ra y 2da entrega)", de_diagrama)
    lineas += indice("Tipos anidados de las clases de los diagramas", del_diagrama_y_anidadas)
    lineas += indice("Otras clases (infraestructura, D-23)", resto)

    lineas += ["## Clases de los diagramas", ""]
    for t in de_diagrama:
        lineas += seccion_de_tipo(t, enlace)
        for anidado in del_diagrama_y_anidadas:
            if anidado.nombre.startswith(t.nombre + "."):
                lineas += seccion_de_tipo(anidado, enlace)

    lineas += ["## Otras clases (infraestructura)", ""]
    paquete_actual = None
    for t in resto:
        if t.paquete != paquete_actual:
            paquete_actual = t.paquete
            lineas += [f"#### Paquete `{paquete_actual}`", ""]
        lineas += seccion_de_tipo(t, enlace)
    return "\n".join(lineas).rstrip() + "\n"


def base_github() -> str | None:
    def git(*args: str) -> str:
        return subprocess.run(["git", *args], cwd=RAIZ, capture_output=True, text=True,
                              check=True).stdout.strip()
    try:
        remoto = git("remote", "get-url", "origin")
        rama = git("rev-parse", "--abbrev-ref", "HEAD")
    except (subprocess.CalledProcessError, FileNotFoundError):
        return None
    remoto = re.sub(r"\.git$", "", remoto)
    remoto = re.sub(r"^git@github\.com:", "https://github.com/", remoto)
    return f"{remoto}/blob/{rama}"


def main() -> None:
    argumentos = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    argumentos.add_argument("--salida", type=Path, default=SALIDA_POR_DEFECTO,
                            help="archivo Markdown a generar (por defecto docs/inventario-clases.md)")
    argumentos.add_argument("--github", action="store_true",
                            help="links absolutos a GitHub con la rama actual en lugar de relativos")
    opciones = argumentos.parse_args()

    salida = opciones.salida if opciones.salida.is_absolute() else (Path.cwd() / opciones.salida)
    salida = salida.resolve()
    github = base_github() if opciones.github else None
    if opciones.github and github is None:
        raise SystemExit("No se pudo leer el remoto 'origin' de git para armar los links a GitHub.")

    tipos: list[Tipo] = []
    for archivo in sorted(FUENTES.rglob("*.java")):
        tipos += LectorJava(archivo).leer()
    for tipo in tipos:
        completar_lombok(tipo)

    salida.parent.mkdir(parents=True, exist_ok=True)
    salida.write_text(generar(tipos, Enlazador(salida, github)), encoding="utf-8")
    cantidad_metodos = sum(len(t.metodos) for t in tipos)
    cantidad_atributos = sum(len(t.atributos) for t in tipos)
    print(f"{len(tipos)} tipos, {cantidad_atributos} atributos y {cantidad_metodos} métodos -> {salida}")


if __name__ == "__main__":
    main()
