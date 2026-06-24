package com.ldy.match.controller;

import com.ldy.common.Result;
import com.ldy.match.service.WorldCupService;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.Map;

@RestController
@RequestMapping("/worldcup")
public class WorldCupController {

    @Resource
    private WorldCupService worldCupService;

    @GetMapping("/overview")
    public Result<?> overview() {
        return Result.success(worldCupService.overview());
    }

    @GetMapping("/groups")
    public Result<?> groups() {
        return Result.success(worldCupService.groups());
    }

    @GetMapping("/fixtures")
    public Result<?> fixtures(@RequestParam(required = false) String group,
                              @RequestParam(required = false) String date) {
        return Result.success(worldCupService.fixtures(group, date));
    }

    @GetMapping("/teams")
    public Result<?> teams(@RequestParam(required = false) String group) {
        return Result.success(worldCupService.teams(group));
    }

    @GetMapping("/teams/{teamId}")
    public Result<?> teamDetail(@PathVariable String teamId) {
        return Result.success(worldCupService.teamDetail(teamId));
    }

    @PostMapping("/predict")
    public Result<?> predict(@RequestBody Map<String, String> body) {
        return Result.success(worldCupService.predict(body));
    }

    @PostMapping("/update-score")
    public Result<?> updateScore(@RequestBody Map<String, Object> body) {
        String fixtureId = (String) body.get("fixtureId");
        int homeScore = ((Number) body.get("homeScore")).intValue();
        int awayScore = ((Number) body.get("awayScore")).intValue();
        return Result.success(worldCupService.updateFixtureScore(fixtureId, homeScore, awayScore));
    }

    @GetMapping("/bracket")
    public Result<?> bracket() {
        return Result.success(worldCupService.bracket());
    }
}
