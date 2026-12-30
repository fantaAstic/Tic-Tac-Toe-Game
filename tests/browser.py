"""Playwright browser smoke/regression tests. Optional --browser selects a custom Chromium."""
import argparse
from pathlib import Path
from playwright.sync_api import sync_playwright, expect
from common import server

parser=argparse.ArgumentParser()
parser.add_argument("artifact",nargs="?",default="target/noughts-and-crosses-2.0.0.jar")
parser.add_argument("--browser")
parser.add_argument("--screenshots",type=Path)
args=parser.parse_args()

with server(args.artifact) as base, sync_playwright() as p:
    browser=p.chromium.launch(executable_path=args.browser,args=["--no-sandbox","--disable-dev-shm-usage","--disable-gpu"])
    page=browser.new_page(viewport={"width":1365,"height":900},color_scheme="light")
    errors=[]
    page.on("pageerror",lambda e:errors.append(str(e)))
    def check_move(index, mark=None):
        button=page.locator(".cell").nth(index)
        with page.expect_response(lambda r:"/api/move" in r.url and r.status==200):
            button.click()
        if mark:expect(button).to_have_text(mark)
    def status(text):expect(page.locator("#status")).to_have_text(text)
    def shot(name):
        if args.screenshots:
            args.screenshots.mkdir(parents=True,exist_ok=True)
            page.screenshot(path=str(args.screenshots/(name+".png")),full_page=True,animations="disabled")
    page.goto(base)
    status("Player One's turn")
    expect(page.locator(".cell")).to_have_count(9)
    shot("desktop-light")
    page.locator('[name=xName]').fill("Alice")
    page.locator('[name=oName]').fill("Bob")
    page.locator("#start").click();status("Alice's turn")
    for idx,mark in [(0,"X"),(3,"O"),(1,"X"),(4,"O"),(2,"X")]:check_move(idx,mark)
    status("Alice wins!")
    expect(page.locator(".cell.win")).to_have_count(3)
    expect(page.locator("#x-score")).to_have_text("1")
    expect(page.locator(".cell:not(:disabled)")).to_have_count(0)
    shot("winning-round")
    page.reload();status("Alice wins!");expect(page.locator("#x-score")).to_have_text("1")
    page.locator("#rematch").click();status("Alice's turn")
    expect(page.locator("#round")).to_have_text("Round 2")
    check_move(0,"X");page.locator("#restart").click();status("Alice's turn");expect(page.locator(".cell.x")).to_have_count(0)
    for idx in [0,1,2,4,3,5,7,6,8]:check_move(idx)
    status("It's a draw!");expect(page.locator("#draw-score")).to_have_text("1")
    page.locator("#theme").click();expect(page.locator("html")).to_have_attribute("data-theme","dark")
    page.reload();expect(page.locator("html")).to_have_attribute("data-theme","dark");status("It's a draw!")
    page.locator('[name=mode][value=COMPUTER]').check()
    page.locator('[name=difficulty][value=HARD]').check()
    page.locator('[name=humanMark]').select_option("O")
    page.locator('[name=oName]').fill("Human")
    page.locator("#start").click()
    status("Human's turn");expect(page.locator(".cell.x")).to_have_count(1)
    expect(page.locator("#x-player")).to_have_text("Computer")
    shot("desktop-dark")
    while page.locator(".cell:not(:disabled)").count():
        btn=page.locator(".cell:not(:disabled)").first
        with page.expect_response(lambda r:"/api/move" in r.url and r.status==200):btn.click()
        # wait until the client has consumed the response
        page.wait_for_timeout(120)
    expect(page.locator("#rematch")).to_be_visible()
    assert page.locator("#status").inner_text()!="Human wins!"
    for difficulty in ["Easy","Medium"]:
        page.locator(f'[name=difficulty][value={difficulty.upper()}]').check()
        page.locator('[name=humanMark]').select_option("X")
        page.locator('[name=xName]').fill("Human")
        page.locator("#start").click();status("Human's turn")
        check_move(4,"X");expect(page.locator(".cell.o")).to_have_count(1)
    page.set_viewport_size({"width":390,"height":844})
    page.locator("#theme").click();expect(page.locator("html")).to_have_attribute("data-theme","light")
    assert page.evaluate("document.documentElement.scrollWidth <= window.innerWidth")
    shot("mobile-light")
    page.locator("#theme").click();shot("mobile-dark")
    assert not errors,errors
    print("PASS: real browser two-player play, win highlights, score, rematch, restart, draw, refresh, themes, all difficulty controls, human X/O, mobile layout; no uncaught page errors")
    browser.close()
