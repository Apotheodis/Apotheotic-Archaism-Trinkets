#!/usr/bin/env python3
"""Conservatively extract Bedrock passive-effect rules without evaluating JS."""
from __future__ import annotations

import re
from typing import Any


def _matching(text: str, start: int, opener: str, closer: str) -> int:
    depth = 0
    quote = None
    escaped = False
    line_comment = False
    block_comment = False
    index = start
    while index < len(text):
        char = text[index]
        next_char = text[index + 1] if index + 1 < len(text) else ""
        if line_comment:
            if char == "\n":
                line_comment = False
            index += 1
            continue
        if block_comment:
            if char == "*" and next_char == "/":
                block_comment = False
                index += 2
            else:
                index += 1
            continue
        if quote:
            if escaped:
                escaped = False
            elif char == "\\":
                escaped = True
            elif char == quote:
                quote = None
            index += 1
            continue
        if char == "/" and next_char == "/":
            line_comment = True
            index += 2
            continue
        if char == "/" and next_char == "*":
            block_comment = True
            index += 2
            continue
        if char in "'\"" + chr(96):
            quote = char
        elif char == opener:
            depth += 1
        elif char == closer:
            depth -= 1
            if depth == 0:
                return index
        index += 1
    raise ValueError("Unbalanced JavaScript source while extracting passive effects")


def _split_top_level(text: str, separator: str = ",") -> list[str]:
    parts: list[str] = []
    stack: list[str] = []
    pairs = {"{": "}", "[": "]", "(": ")"}
    quote = None
    escaped = False
    line_comment = False
    block_comment = False
    start = 0
    index = 0
    while index < len(text):
        char = text[index]
        next_char = text[index + 1] if index + 1 < len(text) else ""
        if line_comment:
            if char == "\n":
                line_comment = False
            index += 1
            continue
        if block_comment:
            if char == "*" and next_char == "/":
                block_comment = False
                index += 2
            else:
                index += 1
            continue
        if quote:
            if escaped:
                escaped = False
            elif char == "\\":
                escaped = True
            elif char == quote:
                quote = None
            index += 1
            continue
        if char == "/" and next_char == "/":
            line_comment = True
            index += 2
            continue
        if char == "/" and next_char == "*":
            block_comment = True
            index += 2
            continue
        if char in "'\"":
            quote = char
        elif char in pairs:
            stack.append(pairs[char])
        elif stack and char == stack[-1]:
            stack.pop()
        elif char == separator and not stack:
            part = text[start:index].strip()
            if part:
                parts.append(part)
            start = index + 1
        index += 1
    tail = text[start:].strip()
    if tail:
        parts.append(tail)
    return parts


def _unquote(value: str) -> str:
    value = value.strip()
    if len(value) >= 2 and value[0] in "'\"" + chr(96) and value[-1] == value[0]:
        return value[1:-1]
    return value


def _parse_properties(object_source: str) -> dict[str, str]:
    source = object_source.strip()
    if not source.startswith("{"):
        raise ValueError("Expected JavaScript object literal")
    source = source[1:_matching(source, 0, "{", "}")]
    properties: dict[str, str] = {}
    for part in _split_top_level(source):
        pair = _split_top_level(part, ":")
        if len(pair) >= 2:
            properties[_unquote(pair[0])] = ":".join(pair[1:]).strip()
    return properties


def _numeric_literal(value: str, field: str) -> int:
    value = value.strip()
    if not re.fullmatch(r"\d+", value):
        raise ValueError(f"Unsupported {field} literal in source passive effect: {value}")
    return int(value)


def _strip_js_comments(source: str) -> str:
    """Remove JavaScript line/block comments while preserving strings and newlines."""
    out: list[str] = []
    quote: str | None = None
    escaped = False
    index = 0
    while index < len(source):
        char = source[index]
        next_char = source[index + 1] if index + 1 < len(source) else ""
        if quote is not None:
            out.append(char)
            if escaped:
                escaped = False
            elif char == "\\":
                escaped = True
            elif char == quote:
                quote = None
            index += 1
            continue
        if char in "'\"" + chr(96):
            quote = char
            out.append(char)
            index += 1
            continue
        if char == "/" and next_char == "/":
            out.extend((" ", " "))
            index += 2
            while index < len(source) and source[index] != "\n":
                out.append(" ")
                index += 1
            continue
        if char == "/" and next_char == "*":
            out.extend((" ", " "))
            index += 2
            while index < len(source):
                if source[index] == "*" and index + 1 < len(source) and source[index + 1] == "/":
                    out.extend((" ", " "))
                    index += 2
                    break
                out.append("\n" if source[index] == "\n" else " ")
                index += 1
            continue
        out.append(char)
        index += 1
    return "".join(out)

def extract_passive_effects(source: str, source_script: str) -> list[dict[str, Any]]:
    source = _strip_js_comments(source)
    function_start = source.find("export function getPassiveEffects")
    if function_start < 0:
        raise ValueError(f"getPassiveEffects export not found in {source_script}")
    return_start = source.find("return {", function_start)
    if return_start < 0:
        raise ValueError(f"getPassiveEffects return object not found in {source_script}")
    object_start = return_start + len("return ")
    object_end = _matching(source, object_start, "{", "}")
    object_body = source[object_start + 1:object_end]

    rules: list[dict[str, Any]] = []
    for entry in _split_top_level(object_body):
        pair = _split_top_level(entry, ":")
        if len(pair) < 2:
            continue
        owner_key = _unquote(pair[0])
        value = ":".join(pair[1:]).strip()
        if not value.startswith("["):
            continue
        array_end = _matching(value, 0, "[", "]")
        for effect_object in _split_top_level(value[1:array_end]):
            if not effect_object.startswith("{"):
                continue
            props = _parse_properties(effect_object)
            if "effect" not in props:
                continue
            rules.append({
                "owner_key": owner_key,
                "effect_id": _unquote(props["effect"]),
                "amplifier_level": _numeric_literal(props.get("level", "1"), "level"),
                "duration_ticks": _numeric_literal(props.get("effectTime", "20"), "effectTime"),
                "condition_expression": props.get("condition", "true").strip(),
                "source_script": source_script,
            })
    return rules

def extract_active_effects(source: str, source_script: str, variable_name: str = "activeEffects") -> list[dict[str, Any]]:
    """Extract handlePlayerAsAttacker.js activeEffects without executing JavaScript.

    Duplicate object keys intentionally use the last value, matching JavaScript
    object-literal semantics (several snow and ring entries are duplicated).
    """
    source = _strip_js_comments(source)
    marker = re.search(r"\bconst\s+" + re.escape(variable_name) + r"\s*=", source)
    if marker is None:
        raise ValueError(f"{variable_name} object not found in {source_script}")
    object_start = source.find("{", marker.end())
    if object_start < 0:
        raise ValueError(f"{variable_name} object body not found in {source_script}")
    object_end = _matching(source, object_start, "{", "}")
    body = source[object_start + 1:object_end]

    rules_by_owner: dict[str, list[dict[str, Any]]] = {}
    for entry in _split_top_level(body):
        pair = _split_top_level(entry, ":")
        if len(pair) < 2:
            continue
        owner_key = _unquote(pair[0])
        value = ":".join(pair[1:]).strip()
        if not value.startswith("["):
            continue
        array_end = _matching(value, 0, "[", "]")
        owner_rules: list[dict[str, Any]] = []
        for effect_object in _split_top_level(value[1:array_end]):
            effect_object = effect_object.strip()
            if not effect_object.startswith("{"):
                continue
            props = _parse_properties(effect_object)
            if "effect" not in props:
                continue
            raw_level = props.get("level", "1").strip()
            condition_expression = props.get("condition", "true").strip()
            if re.fullmatch(r"\d+", raw_level):
                amplifier_level = int(raw_level)
            else:
                # Three source rules intentionally use a boolean dimension
                # comparison as their "level". JavaScript adds true as 1 and
                # false as 0, so fold that expression into the rule condition.
                condition_expression = f"({condition_expression}) && ({raw_level})"
                amplifier_level = 1
            owner_rules.append({
                "owner_key": owner_key,
                "effect_id": _unquote(props["effect"]),
                "amplifier_level": amplifier_level,
                "duration_ticks": _numeric_literal(props.get("effectTime", "20"), "effectTime"),
                "condition_expression": condition_expression,
                "source_script": source_script,
            })
        rules_by_owner[owner_key] = owner_rules

    return [rule for owner_rules in rules_by_owner.values() for rule in owner_rules]


def extract_tag_immunities(source: str, source_script: str) -> dict[str, list[str]]:
    """Extract the source tagImmunities object as owner-key -> effect IDs."""
    source = _strip_js_comments(source)
    marker = source.find("export const tagImmunities")
    if marker < 0:
        raise ValueError(f"tagImmunities export not found in {source_script}")
    object_start = source.find("{", marker)
    if object_start < 0:
        raise ValueError(f"tagImmunities object not found in {source_script}")
    object_end = _matching(source, object_start, "{", "}")
    body = source[object_start + 1:object_end]
    result: dict[str, list[str]] = {}
    for entry in _split_top_level(body):
        pair = _split_top_level(entry, ":")
        if len(pair) < 2:
            continue
        owner_key = _unquote(pair[0])
        value = ":".join(pair[1:]).strip()
        if not value.startswith("["):
            continue
        array_end = _matching(value, 0, "[", "]")
        effects = [_unquote(item) for item in _split_top_level(value[1:array_end]) if item.strip()]
        result[owner_key] = effects
    return result
