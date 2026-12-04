#!/usr/bin/env python3
"""
Tiny source preprocessor for building Better Server List for several Minecraft versions.

Usage: preprocess.py <minecraft version> <source dir> <output dir>

Blocks look like this (the source in src/ is always written for the newest version):

    //#if MC>=12109
    code for 1.21.9 and newer
    //#else
    //$$ code for older versions
    //#endif

MC is the Minecraft version as a number: 1.21.6 -> 12106, 1.21.11 -> 12111.
Supported operators: >=, <=, >, <, ==, !=. Conditions can be joined with && and ||.
"""
import os
import re
import shutil
import sys


def version_number(v):
    parts = [int(p) for p in v.split('.')]
    while len(parts) < 3:
        parts.append(0)
    return parts[0] * 10000 + parts[1] * 100 + parts[2]


def evaluate(cond, mc):
    def atom(a):
        m = re.fullmatch(r'\s*MC\s*(>=|<=|==|!=|>|<)\s*(\d+)\s*', a)
        if not m:
            raise ValueError('bad condition: ' + a)
        op, n = m.group(1), int(m.group(2))
        return {'>=': mc >= n, '<=': mc <= n, '==': mc == n, '!=': mc != n, '>': mc > n, '<': mc < n}[op]
    return any(all(atom(a) for a in part.split('&&')) for part in cond.split('||'))


def process(text, mc, path):
    out = []
    stack = []  # [parent_active, branch_taken, current_active]
    for no, line in enumerate(text.split('\n'), 1):
        s = line.strip()
        active = all(f[2] for f in stack)
        if s.startswith('//#if '):
            ok = evaluate(s[6:], mc)
            stack.append([active, ok, ok])
            out.append(line)
            continue
        if s.startswith('//#elseif '):
            f = stack[-1]
            ok = not f[1] and evaluate(s[10:], mc)
            f[1] |= ok
            f[2] = ok
            out.append(line)
            continue
        if s == '//#else':
            f = stack[-1]
            f[2] = not f[1]
            f[1] = True
            out.append(line)
            continue
        if s == '//#endif':
            if not stack:
                raise ValueError(f'{path}:{no}: //#endif without //#if')
            stack.pop()
            out.append(line)
            continue
        if not stack:
            out.append(line)
            continue
        indent = line[:len(line) - len(line.lstrip())]
        body = line.lstrip()
        if active:
            if body.startswith('//$$ '):
                body = body[5:]
            elif body == '//$$':
                body = ''
            out.append(indent + body)
        else:
            if body and not body.startswith('//$$'):
                body = '//$$ ' + body
            out.append(indent + body)
    if stack:
        raise ValueError(f'{path}: missing //#endif')
    return '\n'.join(out)


def main():
    mc = version_number(sys.argv[1])
    src, dst = sys.argv[2], sys.argv[3]
    if os.path.exists(dst):
        shutil.rmtree(dst)
    for root, _, files in os.walk(src):
        for name in files:
            p = os.path.join(root, name)
            q = os.path.join(dst, os.path.relpath(p, src))
            os.makedirs(os.path.dirname(q), exist_ok=True)
            if name.endswith('.java'):
                with open(p, encoding='utf-8') as fh:
                    text = fh.read()
                with open(q, 'w', encoding='utf-8') as fh:
                    fh.write(process(text, mc, p))
            else:
                shutil.copy2(p, q)


if __name__ == '__main__':
    main()
