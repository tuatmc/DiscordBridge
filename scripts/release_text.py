"""リリースの本文と, mainに入れたときにリリースがどう変わるかの説明を書く."""

import hashlib
from typing import NamedTuple

from modules import Kind, ModuleError, all_modules, git, kind_of, parse_properties, read_properties
from release_plan import BUILT_FROM, Action, ReleaseError, is_jar_of, jar_prefix, jars_of, tag_versions

LOADERS = {
    "Fabric": {"fabric-loader": "Fabric Loader", "fabric-api": "Fabric API"},
    "Forge": {"forge": "Forge"},
    "NeoForge": {"neoforge": "NeoForge"},
}
BETA = " (ベータ版)"
SHA256 = "sha256:"
DEVELOPMENT_NOTICE = "開発中のバージョン (1.0.0より前). / This is a development version (before 1.0.0)."
UNOFFICIAL_NOTICE = (
    "DiscordBridgeは非公式のもので, Discord Inc. とは関係ありません. "
    "/ DiscordBridge is unofficial and not affiliated with Discord Inc."
)


class Jar(NamedTuple):
    """本文の表に載せるjar. sha256は分からなければ空."""

    name: str
    sha256: str


def sha256_of(path):
    with path.open("rb") as file:
        return hashlib.file_digest(file, "sha256").hexdigest()


def files_in(directory):
    return {path.name: path for path in directory.iterdir() if path.is_file()} if directory else {}


def built_jars(plan, directory):
    """作ったjarをモジュールに当てる. モジュールごとにちょうど1つで, ほかのjarは無いこと."""
    files = files_in(directory)
    jars = {}
    for module in plan.build:
        names = [name for name in files if is_jar_of(name, plan.version, module)]
        if len(names) != 1:
            raise ReleaseError(f"{module} の作ったjarが{len(names)}個ある: {names}")
        jars[module] = Jar(names[0], sha256_of(files[names[0]]))
    unknown = sorted(set(files) - {jar.name for jar in jars.values()})
    if unknown:
        raise ReleaseError(f"作るはずでないjarがある: {unknown}")
    return jars


def pending_jars(plan):
    return {module: Jar(f"{jar_prefix(plan.version, module)}*.jar", "") for module in plan.build}


def kept_jar(module, plan, files, preview):
    """残すjar. sha256は落としたファイルがあればそれから, 無ければ資産の digest から."""
    assets = jars_of(module, plan.version, plan.keep)
    if len(assets) != 1:
        raise ReleaseError(f"{module} の残すjarが{len(assets)}個ある")
    asset = assets[0]
    if asset.name in files:
        return Jar(asset.name, sha256_of(files[asset.name]))
    if not asset.digest.startswith(SHA256) and not preview:
        raise ReleaseError(f"{asset.name} の digest が空で, 落としたファイルも無い")
    return Jar(asset.name, asset.digest.removeprefix(SHA256))


def jars_by_module(plan, modules, jars_directory, kept_directory):
    preview = jars_directory is None
    jars = pending_jars(plan) if preview else built_jars(plan, jars_directory)
    files = files_in(kept_directory)
    kept = {module: kept_jar(module, plan, files, preview) for module in modules if module not in jars}
    return jars | kept


def loader_versions(module, properties, suffix):
    versions = []
    for key, name in LOADERS[module.runtime].items():
        version = properties.get(key + suffix)
        if not version:
            raise ReleaseError(f"{module.properties_path} に {key}{suffix} が無い")
        versions.append(f"{name} {version.removeprefix(f'{module.minecraft}-')}")
    return versions


def is_beta(module):
    return any(version.endswith("-beta") for version in loader_versions(module, read_properties(module), ""))


def table_row(module, jar):
    minimum = ", ".join(loader_versions(module, read_properties(module), ".min"))
    beta = BETA if is_beta(module) else ""
    sha256 = f"`{jar.sha256}`" if jar.sha256 else "公開のときに出す"
    return f"| {module.runtime} | {module.minecraft} | {minimum} | `{jar.name}`{beta} | {sha256} |"


def notice_section(version):
    notices = [DEVELOPMENT_NOTICE] if version.is_development else []
    return [line for notice in [*notices, UNOFFICIAL_NOTICE] for line in (notice, "")]


def jar_section(modules, jars):
    return [
        "## jar",
        "",
        "| ローダー | Minecraft | 対応するローダー (このバージョン以降) | jar | sha256 |",
        "| --- | --- | --- | --- | --- |",
        *(table_row(module, jars[module]) for module in modules),
    ]


def usage_section(has_beta):
    lines = [
        "## 使い方",
        "",
        "- ローダーとMinecraftに合うjarを1つ, サーバーの`mods`に入れる. "
        "サーバーだけに入れればよく, クライアントには要らない",
        "- FabricにはFabric APIも要る",
        "- Fabricのjarは Night Config (LGPL-3.0) を含む. "
        "バージョンとソースの場所はjarの中の`licenses/night-config/NOTICE.txt`にある",
        "- jarは, ローダーやMinecraftの更新で, このリリースの中で置き換わる. 持っているjarは表のsha256で見分ける",
    ]
    if has_beta:
        lines.append("- 「ベータ版」の行は, ローダーがまだベータ版. 正式版が出たらjarを置き換える")
    return lines


def previous_tag(version):
    """変更の一覧の起点. 今のバージョンより小さい一番大きいタグで, 無ければ今のバージョンのタグ."""
    versions = tag_versions()
    older = [tagged for tagged in versions if tagged < version]
    if older:
        return f"v{older[-1]}"
    return f"v{version}" if version in versions else None


def mod_code_commits(revisions):
    """merge commitでなく, Modのコードを変えたコミットの1行目."""
    output = git("log", "--no-merges", "-z", "--name-only", "--no-renames", "--format=%x1e%s", revisions)
    for commit in output.split("\x1e")[1:]:
        subject, _, paths = commit.partition("\0")
        if any(kind_of(path) == Kind.MOD_CODE for path in paths.lstrip("\n").split("\0") if path):
            yield subject


def changes_section(version):
    tag = previous_tag(version)
    if tag is None:
        return []
    subjects = list(mod_code_commits(f"{tag}..HEAD"))
    return [f"## {tag} からの変更", "", *(f"- {subject}" for subject in subjects or ["Modのコードの変更は無い"]), ""]


def notes(plan, jars_directory, kept_directory):
    """リリースの本文. 最後の行に, 次の更新が差を取るコミット (HEAD) を書く."""
    modules = all_modules()
    jars = jars_by_module(plan, modules, jars_directory, kept_directory)
    lines = [
        *notice_section(plan.version),
        *jar_section(modules, jars),
        "",
        *usage_section(any(map(is_beta, modules))),
        "",
        *changes_section(plan.version),
        f"{BUILT_FROM}{git('rev-parse', 'HEAD').strip()}",
    ]
    return "\n".join(lines)


def same_loader(module, commit):
    """jarを作ったコミットとHEADで, ビルドに使うローダーのバージョンが同じか."""
    try:
        before = parse_properties(git("show", f"{commit}:{module.properties_path}"))
    except ModuleError:
        return False
    now = read_properties(module)
    return all(before.get(key) == now.get(key) for key in LOADERS[module.runtime])


def changed_jars(plan, release):
    """作り直すモジュールを, 同じ名前で中身が替わるもの, 名前が変わるもの, 足すものに分ける."""
    same, renamed, added = [], [], []
    for module in plan.build:
        if not jars_of(module, plan.version, release.jars):
            added.append(str(module))
        elif plan.commit is None or same_loader(module, plan.commit):
            same.append(str(module))
        else:
            renamed.append(str(module))
    return same, renamed, added


def removed_jars(plan, release):
    """消すjarの数と説明. モジュールの無いjarと, 1つのモジュールに2つ以上あるjarの余分."""
    modules = all_modules()
    items = [jar.name for jar in release.jars if not any(is_jar_of(jar.name, plan.version, m) for m in modules)]
    count = len(items)
    for module in modules:
        names = [jar.name for jar in jars_of(module, plan.version, release.jars)]
        if len(names) > 1:
            count += len(names) - 1
            items.append(f"{module} の{len(names)}個のうち{len(names) - 1}個: {' / '.join(names)}")
    return count, items


def count_line(label, items, strong=False, count=None):
    text = f"{label}: {len(items) if count is None else count}個"
    if strong and items:
        text = f"**{text}**"
    return f"- {text}" + (f" ({', '.join(items)})" if items else "")


def update_status(plan, release):
    same, renamed, added = changed_jars(plan, release)
    removed_count, removed = removed_jars(plan, release)
    lines = [
        f"{plan.tag} を更新する. {plan.reason}",
        "",
        count_line("同じ名前で中身が替わるjar", same, strong=True),
        count_line("名前が変わるjar", renamed),
        count_line("足すjar", added),
        count_line("消すjar", removed, count=removed_count),
        f"- 変わらないjar: {len(plan.keep)}個",
    ]
    leftovers = len(release.assets) - len(release.jars)
    if release.prerelease != plan.version.is_development:
        lines.append(f"- Pre-releaseの印を{'付ける' if plan.version.is_development else '外す'}")
    if leftovers:
        lines.append(f"- 前の実行の残り (`next-` とアップロードの途中のもの) を消す: {leftovers}個")
    if same:
        lines += ["", "Modのバージョンを上げずにjarの中身が替わる. 上げるなら`gradle.properties`の`version`を変える"]
    return lines


def status(plan, release):
    """今のコミットをmainに入れたら, リリースがどう変わるか."""
    if plan.action == Action.CREATE:
        lines = [f"{plan.tag} を新しく公開する. jar: {len(plan.build)}個"]
    elif plan.action == Action.NONE:
        lines = [f"{plan.tag} は変わらない"]
    else:
        lines = update_status(plan, release)
    return "\n".join(["## リリース", "", *lines])
